package com.splitease.backend.service;

import com.splitease.backend.dto.BalanceDtos.*;
import com.splitease.backend.entity.Expense;
import com.splitease.backend.entity.ExpenseSplit;
import com.splitease.backend.entity.GroupMember;
import com.splitease.backend.entity.User;
import com.splitease.backend.repository.ExpenseRepository;
import com.splitease.backend.repository.GroupMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

/**
 * Computes, for a group:
 *  1. Each member's net balance (positive = owed money, negative = owes money).
 *  2. A simplified settlement plan: the minimum-ish number of payments needed to
 *     zero everyone out, using a greedy "biggest creditor <-> biggest debtor" match.
 *
 * Note on the algorithm: finding the *provably* minimum number of transactions for
 * arbitrary debt graphs is NP-hard in general. This greedy max-heap approach is the
 * standard practical heuristic used by real expense-splitting apps - it doesn't
 * guarantee the mathematical minimum in every edge case, but it's close to optimal
 * in practice and runs in O(n log n) instead of exponential time.
 */
@Service
@RequiredArgsConstructor
public class BalanceService {

    // Balances smaller than this (in rupees) are treated as zero - avoids leftover
    // paisa-level "transactions" caused by floating/rounding noise.
    private static final BigDecimal ZERO_TOLERANCE = new BigDecimal("0.01");

    private final ExpenseRepository expenseRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final GroupService groupService;

    @Transactional(readOnly = true)
    public GroupBalancesResponse getBalances(Long currentUserId, Long groupId) {
        groupService.getGroupOrThrow(groupId);
        groupService.assertIsMember(groupId, currentUserId);

        Map<Long, MemberLedger> ledgers = buildLedgers(groupId);

        List<MemberBalance> balances = ledgers.values().stream()
                .map(l -> new MemberBalance(
                        l.user.getId(),
                        l.user.getFullName(),
                        l.totalPaid.setScale(2, java.math.RoundingMode.HALF_UP),
                        l.totalOwed.setScale(2, java.math.RoundingMode.HALF_UP),
                        l.totalPaid.subtract(l.totalOwed).setScale(2, java.math.RoundingMode.HALF_UP)
                ))
                .sorted(Comparator.comparing(MemberBalance::netBalance).reversed())
                .toList();

        return new GroupBalancesResponse(groupId, balances);
    }

    @Transactional(readOnly = true)
    public GroupSettlementResponse getSettlement(Long currentUserId, Long groupId) {
        groupService.getGroupOrThrow(groupId);
        groupService.assertIsMember(groupId, currentUserId);

        Map<Long, MemberLedger> ledgers = buildLedgers(groupId);
        List<SettlementTransaction> transactions = simplifyDebts(ledgers);

        return new GroupSettlementResponse(groupId, transactions);
    }

    // --- core computation ---

    private Map<Long, MemberLedger> buildLedgers(Long groupId) {
        List<GroupMember> members = groupMemberRepository.findByGroupId(groupId);

        Map<Long, MemberLedger> ledgers = new LinkedHashMap<>();
        for (GroupMember member : members) {
            ledgers.put(member.getUser().getId(), new MemberLedger(member.getUser()));
        }

        List<Expense> expenses = expenseRepository.findByGroupId(groupId);
        for (Expense expense : expenses) {
            Long payerId = expense.getPaidBy().getId();
            ledgers.computeIfAbsent(payerId, id -> new MemberLedger(expense.getPaidBy()))
                    .totalPaid = ledgers.get(payerId).totalPaid.add(expense.getAmount());

            for (ExpenseSplit split : expense.getSplits()) {
                Long owerId = split.getUser().getId();
                ledgers.computeIfAbsent(owerId, id -> new MemberLedger(split.getUser()))
                        .totalOwed = ledgers.get(owerId).totalOwed.add(split.getShareAmount());
            }
        }

        return ledgers;
    }

    private List<SettlementTransaction> simplifyDebts(Map<Long, MemberLedger> ledgers) {
        // Max-heaps keyed by |net balance|: one for people who are owed money (creditors),
        // one for people who owe money (debtors).
        PriorityQueue<Balance> creditors = new PriorityQueue<>(
                Comparator.comparing((Balance b) -> b.amount).reversed()
        );
        PriorityQueue<Balance> debtors = new PriorityQueue<>(
                Comparator.comparing((Balance b) -> b.amount).reversed()
        );

        for (MemberLedger ledger : ledgers.values()) {
            BigDecimal net = ledger.totalPaid.subtract(ledger.totalOwed);
            if (net.compareTo(ZERO_TOLERANCE) > 0) {
                creditors.add(new Balance(ledger.user, net));
            } else if (net.negate().compareTo(ZERO_TOLERANCE) > 0) {
                debtors.add(new Balance(ledger.user, net.negate()));
            }
            // else: effectively zero, already settled, nothing to do
        }

        List<SettlementTransaction> transactions = new ArrayList<>();

        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Balance biggestCreditor = creditors.poll();
            Balance biggestDebtor = debtors.poll();

            BigDecimal settleAmount = biggestCreditor.amount.min(biggestDebtor.amount)
                    .setScale(2, java.math.RoundingMode.HALF_UP);

            transactions.add(new SettlementTransaction(
                    biggestDebtor.user.getId(),
                    biggestDebtor.user.getFullName(),
                    biggestCreditor.user.getId(),
                    biggestCreditor.user.getFullName(),
                    settleAmount
            ));

            BigDecimal creditorRemaining = biggestCreditor.amount.subtract(settleAmount);
            BigDecimal debtorRemaining = biggestDebtor.amount.subtract(settleAmount);

            if (creditorRemaining.compareTo(ZERO_TOLERANCE) > 0) {
                creditors.add(new Balance(biggestCreditor.user, creditorRemaining));
            }
            if (debtorRemaining.compareTo(ZERO_TOLERANCE) > 0) {
                debtors.add(new Balance(biggestDebtor.user, debtorRemaining));
            }
        }

        return transactions;
    }

    // --- small internal helper types ---

    private static class MemberLedger {
        final User user;
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal totalOwed = BigDecimal.ZERO;

        MemberLedger(User user) {
            this.user = user;
        }
    }

    private record Balance(User user, BigDecimal amount) {}
}
