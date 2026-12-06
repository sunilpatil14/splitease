package com.splitease.backend.service;

import com.splitease.backend.dto.ExpenseDtos.*;
import com.splitease.backend.entity.*;
import com.splitease.backend.exception.ApiException;
import com.splitease.backend.repository.ExpenseRepository;
import com.splitease.backend.repository.GroupMemberRepository;
import com.splitease.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExpenseService {

    private static final BigDecimal PENNY_TOLERANCE = new BigDecimal("0.02");

    private final ExpenseRepository expenseRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final GroupService groupService;

    @Transactional
    public ExpenseResponse createExpense(Long currentUserId, Long groupId, CreateExpenseRequest request) {
        Group group = groupService.getGroupOrThrow(groupId);
        groupService.assertIsMember(groupId, currentUserId);

        User paidBy = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND));

        List<GroupMember> groupMembers = groupMemberRepository.findByGroupId(groupId);
        if (groupMembers.isEmpty()) {
            throw new ApiException("Group has no members", HttpStatus.BAD_REQUEST);
        }

        SplitType splitType = parseSplitType(request.splitType());

        Expense expense = Expense.builder()
                .group(group)
                .paidBy(paidBy)
                .description(request.description())
                .amount(request.amount())
                .category(request.category() == null || request.category().isBlank() ? "GENERAL" : request.category())
                .splitType(splitType)
                .expenseDate(request.expenseDate() != null ? request.expenseDate() : java.time.LocalDate.now())
                .build();

        List<ExpenseSplit> splits = computeSplits(expense, splitType, request, groupMembers);
        expense.getSplits().addAll(splits);

        expense = expenseRepository.save(expense);
        return toResponse(expense);
    }

    @Transactional(readOnly = true)
    public Page<ExpenseResponse> listExpenses(Long currentUserId, Long groupId, Pageable pageable) {
        groupService.assertIsMember(groupId, currentUserId);
        return expenseRepository.findByGroupIdOrderByExpenseDateDesc(groupId, pageable)
                .map(this::toResponse);
    }

    // --- split calculation: the core logic that proves you understand the domain ---

    private List<ExpenseSplit> computeSplits(
            Expense expense, SplitType splitType, CreateExpenseRequest request, List<GroupMember> groupMembers
    ) {
        BigDecimal amount = request.amount();

        return switch (splitType) {
            case EQUAL -> splitEqually(expense, amount, groupMembers);
            case EXACT -> splitByExactAmounts(expense, amount, request.splits());
            case PERCENTAGE -> splitByPercentage(expense, amount, request.splits());
            case SHARES -> splitByShares(expense, amount, request.splits());
        };
    }

    private List<ExpenseSplit> splitEqually(Expense expense, BigDecimal amount, List<GroupMember> members) {
        int n = members.size();
        BigDecimal baseShare = amount.divide(BigDecimal.valueOf(n), 2, RoundingMode.DOWN);
        BigDecimal distributed = baseShare.multiply(BigDecimal.valueOf(n));
        BigDecimal remainder = amount.subtract(distributed); // leftover paise from integer division

        List<ExpenseSplit> result = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            BigDecimal share = baseShare;
            // give the leftover paise to the first member(s) so the total matches exactly
            if (remainder.compareTo(BigDecimal.ZERO) > 0) {
                share = share.add(new BigDecimal("0.01"));
                remainder = remainder.subtract(new BigDecimal("0.01"));
            }
            result.add(ExpenseSplit.builder()
                    .expense(expense)
                    .user(members.get(i).getUser())
                    .shareAmount(share)
                    .build());
        }
        return result;
    }

    private List<ExpenseSplit> splitByExactAmounts(Expense expense, BigDecimal amount, List<SplitInput> splits) {
        requireSplitsProvided(splits);
        BigDecimal sum = splits.stream().map(SplitInput::value).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertCloseEnough(sum, amount, "Exact split amounts must add up to the total expense amount");

        return splits.stream()
                .map(s -> ExpenseSplit.builder()
                        .expense(expense)
                        .user(userRepository.findById(s.userId())
                                .orElseThrow(() -> new ApiException("User " + s.userId() + " not found", HttpStatus.BAD_REQUEST)))
                        .shareAmount(s.value())
                        .build())
                .collect(Collectors.toList());
    }

    private List<ExpenseSplit> splitByPercentage(Expense expense, BigDecimal amount, List<SplitInput> splits) {
        requireSplitsProvided(splits);
        BigDecimal totalPercent = splits.stream().map(SplitInput::value).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertCloseEnough(totalPercent, new BigDecimal("100"), "Percentages must add up to 100");

        List<ExpenseSplit> result = new java.util.ArrayList<>();
        BigDecimal runningTotal = BigDecimal.ZERO;
        for (int i = 0; i < splits.size(); i++) {
            SplitInput s = splits.get(i);
            BigDecimal share;
            if (i == splits.size() - 1) {
                // last member absorbs any rounding remainder so the total is exact
                share = amount.subtract(runningTotal).setScale(2, RoundingMode.HALF_UP);
            } else {
                share = amount.multiply(s.value()).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                runningTotal = runningTotal.add(share);
            }
            result.add(ExpenseSplit.builder()
                    .expense(expense)
                    .user(userRepository.findById(s.userId())
                            .orElseThrow(() -> new ApiException("User " + s.userId() + " not found", HttpStatus.BAD_REQUEST)))
                    .shareAmount(share)
                    .build());
        }
        return result;
    }

    private List<ExpenseSplit> splitByShares(Expense expense, BigDecimal amount, List<SplitInput> splits) {
        requireSplitsProvided(splits);
        BigDecimal totalShares = splits.stream().map(SplitInput::value).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalShares.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException("Total shares must be greater than zero", HttpStatus.BAD_REQUEST);
        }

        List<ExpenseSplit> result = new java.util.ArrayList<>();
        BigDecimal runningTotal = BigDecimal.ZERO;
        for (int i = 0; i < splits.size(); i++) {
            SplitInput s = splits.get(i);
            BigDecimal share;
            if (i == splits.size() - 1) {
                share = amount.subtract(runningTotal).setScale(2, RoundingMode.HALF_UP);
            } else {
                share = amount.multiply(s.value()).divide(totalShares, 2, RoundingMode.HALF_UP);
                runningTotal = runningTotal.add(share);
            }
            result.add(ExpenseSplit.builder()
                    .expense(expense)
                    .user(userRepository.findById(s.userId())
                            .orElseThrow(() -> new ApiException("User " + s.userId() + " not found", HttpStatus.BAD_REQUEST)))
                    .shareAmount(share)
                    .build());
        }
        return result;
    }

    private void requireSplitsProvided(List<SplitInput> splits) {
        if (splits == null || splits.isEmpty()) {
            throw new ApiException("Splits must be provided for this split type", HttpStatus.BAD_REQUEST);
        }
    }

    private void assertCloseEnough(BigDecimal actual, BigDecimal expected, String message) {
        if (actual.subtract(expected).abs().compareTo(PENNY_TOLERANCE) > 0) {
            throw new ApiException(message + " (got " + actual + ", expected " + expected + ")", HttpStatus.BAD_REQUEST);
        }
    }

    private SplitType parseSplitType(String raw) {
        try {
            return SplitType.valueOf(raw.toUpperCase());
        } catch (Exception e) {
            throw new ApiException("Invalid splitType. Must be one of EQUAL, PERCENTAGE, EXACT, SHARES", HttpStatus.BAD_REQUEST);
        }
    }

    private ExpenseResponse toResponse(Expense expense) {
        List<ExpenseSplitResponse> splitResponses = expense.getSplits().stream()
                .map(s -> new ExpenseSplitResponse(s.getUser().getId(), s.getUser().getFullName(), s.getShareAmount()))
                .toList();

        return new ExpenseResponse(
                expense.getId(),
                expense.getGroup().getId(),
                expense.getPaidBy().getId(),
                expense.getPaidBy().getFullName(),
                expense.getDescription(),
                expense.getAmount(),
                expense.getCategory(),
                expense.getSplitType().name(),
                expense.getExpenseDate(),
                expense.getCreatedAt(),
                splitResponses
        );
    }
}