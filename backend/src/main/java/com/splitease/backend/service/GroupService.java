package com.splitease.backend.service;

import com.splitease.backend.dto.GroupDtos.*;
import com.splitease.backend.entity.*;
import com.splitease.backend.exception.ApiException;
import com.splitease.backend.repository.ExpenseRepository;
import com.splitease.backend.repository.GroupMemberRepository;
import com.splitease.backend.repository.GroupRepository;
import com.splitease.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GroupService {

    // Balances below this (in rupees) are treated as zero when deciding whether a
    // member can be safely removed from a group.
    private static final BigDecimal ZERO_TOLERANCE = new BigDecimal("0.01");

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final ExpenseRepository expenseRepository;
    private final NotificationService notificationService;

    @Transactional
    public GroupResponse createGroup(Long currentUserId, CreateGroupRequest request) {
        User creator = getUserOrThrow(currentUserId);

        Group group = Group.builder()
                .name(request.name())
                .description(request.description())
                .createdBy(creator)
                .build();

        group = groupRepository.save(group);

        GroupMember ownerMembership = GroupMember.builder()
                .group(group)
                .user(creator)
                .role(GroupRole.ADMIN)
                .build();
        groupMemberRepository.save(ownerMembership);

        return toResponse(group);
    }

    @Transactional(readOnly = true)
    public List<GroupResponse> listGroupsForUser(Long currentUserId) {
        return groupRepository.findAllForUser(currentUserId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public GroupResponse getGroup(Long currentUserId, Long groupId) {
        Group group = getGroupOrThrow(groupId);
        assertIsMember(groupId, currentUserId);
        return toResponse(group);
    }

    @Transactional
    public GroupResponse addMember(Long currentUserId, Long groupId, AddMemberRequest request) {
        Group group = getGroupOrThrow(groupId);
        assertIsMember(groupId, currentUserId);

        User toAdd = userRepository.findByEmail(request.email().toLowerCase())
                .orElseThrow(() -> new ApiException("No user found with that email", HttpStatus.NOT_FOUND));

        if (groupMemberRepository.existsByGroupIdAndUserId(groupId, toAdd.getId())) {
            throw new ApiException("User is already a member of this group", HttpStatus.CONFLICT);
        }

        GroupMember member = GroupMember.builder()
                .group(group)
                .user(toAdd)
                .role(GroupRole.MEMBER)
                .build();
        groupMemberRepository.save(member);

        User addedBy = userRepository.findById(currentUserId).orElse(null);
        if (addedBy != null) {
            // Fire-and-forget: runs on a background thread (see NotificationService),
            // never blocks or fails this request even if the email send has trouble.
            notificationService.sendGroupInviteEmail(toAdd, group, addedBy);
        }

        return toResponse(group);
    }

    @Transactional
    public GroupResponse removeMember(Long currentUserId, Long groupId, Long targetUserId) {
        Group group = getGroupOrThrow(groupId);

        GroupRole requesterRole = getRole(groupId, currentUserId);
        if (requesterRole != GroupRole.ADMIN) {
            throw new ApiException("Only a group admin can remove members", HttpStatus.FORBIDDEN);
        }

        GroupMember targetMembership = groupMemberRepository.findByGroupIdAndUserId(groupId, targetUserId)
                .orElseThrow(() -> new ApiException("That user is not a member of this group", HttpStatus.NOT_FOUND));

        if (targetUserId.equals(group.getCreatedBy().getId())) {
            throw new ApiException("The group creator cannot be removed", HttpStatus.BAD_REQUEST);
        }

        BigDecimal netBalance = computeNetBalance(groupId, targetUserId);
        if (netBalance.abs().compareTo(ZERO_TOLERANCE) > 0) {
            throw new ApiException(
                    "This member has an outstanding balance of " + netBalance.abs()
                            + " and must be settled before they can be removed",
                    HttpStatus.CONFLICT
            );
        }

        groupMemberRepository.delete(targetMembership);
        return toResponse(group);
    }

    // --- helpers used by other services too ---

    public void assertIsMember(Long groupId, Long userId) {
        if (!groupMemberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new ApiException("You are not a member of this group", HttpStatus.FORBIDDEN);
        }
    }

    public GroupRole getRole(Long groupId, Long userId) {
        return groupMemberRepository.findByGroupIdAndUserId(groupId, userId)
                .map(GroupMember::getRole)
                .orElseThrow(() -> new ApiException("You are not a member of this group", HttpStatus.FORBIDDEN));
    }

    public Group getGroupOrThrow(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ApiException("Group not found", HttpStatus.NOT_FOUND));
    }

    private User getUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND));
    }

    // Paid minus owed, across every expense in the group, for one user.
    // Kept here (rather than reusing BalanceService) to avoid a circular
    // dependency between GroupService and BalanceService.
    private BigDecimal computeNetBalance(Long groupId, Long userId) {
        List<Expense> expenses = expenseRepository.findByGroupId(groupId);

        BigDecimal paid = expenses.stream()
                .filter(e -> e.getPaidBy().getId().equals(userId))
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal owed = expenses.stream()
                .flatMap(e -> e.getSplits().stream())
                .filter(s -> s.getUser().getId().equals(userId))
                .map(ExpenseSplit::getShareAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return paid.subtract(owed);
    }

    // Queries membership fresh from the repository rather than relying on the
    // entity's in-memory collection, so the response is always accurate -
    // including right after an add/remove in the same transaction.
    private GroupResponse toResponse(Group group) {
        List<GroupMemberResponse> memberResponses = groupMemberRepository.findByGroupId(group.getId())
                .stream()
                .map(m -> new GroupMemberResponse(
                        m.getUser().getId(),
                        m.getUser().getFullName(),
                        m.getUser().getEmail(),
                        m.getRole().name()
                ))
                .toList();

        return new GroupResponse(
                group.getId(),
                group.getName(),
                group.getDescription(),
                group.getCreatedBy().getId(),
                group.getCreatedAt(),
                memberResponses
        );
    }
}
