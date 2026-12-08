package com.splitease.backend;

import com.splitease.backend.entity.*;
import com.splitease.backend.exception.ApiException;
import com.splitease.backend.repository.ExpenseRepository;
import com.splitease.backend.repository.GroupMemberRepository;
import com.splitease.backend.repository.GroupRepository;
import com.splitease.backend.repository.UserRepository;
import com.splitease.backend.service.GroupService;
import com.splitease.backend.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class GroupServiceTest {

    private GroupRepository groupRepository;
    private GroupMemberRepository groupMemberRepository;
    private UserRepository userRepository;
    private ExpenseRepository expenseRepository;
    private NotificationService notificationService;
    private GroupService groupService;

    private User admin, settledMember, owingMember;
    private Group group;

    @BeforeEach
    void setUp() {
        groupRepository = Mockito.mock(GroupRepository.class);
        groupMemberRepository = Mockito.mock(GroupMemberRepository.class);
        userRepository = Mockito.mock(UserRepository.class);
        expenseRepository = Mockito.mock(ExpenseRepository.class);
        notificationService = Mockito.mock(NotificationService.class);
        groupService = new GroupService(groupRepository, groupMemberRepository, userRepository, expenseRepository, notificationService);

        admin = User.builder().id(1L).fullName("Admin").email("admin@test.com").build();
        settledMember = User.builder().id(2L).fullName("Settled").email("settled@test.com").build();
        owingMember = User.builder().id(3L).fullName("Owing").email("owing@test.com").build();

        group = Group.builder().id(1L).name("Test Group").createdBy(admin).build();
        when(groupRepository.findById(1L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupId(1L)).thenReturn(List.of());
    }

    @Test
    void nonAdminCannotRemoveAMember() {
        when(groupMemberRepository.findByGroupIdAndUserId(1L, settledMember.getId()))
                .thenReturn(Optional.of(membershipOf(settledMember, GroupRole.MEMBER)));

        ApiException ex = assertThrows(ApiException.class,
                () -> groupService.removeMember(settledMember.getId(), 1L, owingMember.getId()));
        assertTrue(ex.getMessage().contains("admin"));
    }

    @Test
    void adminCannotRemoveAMemberWithAnOutstandingBalance() {
        when(groupMemberRepository.findByGroupIdAndUserId(1L, admin.getId()))
                .thenReturn(Optional.of(membershipOf(admin, GroupRole.ADMIN)));
        when(groupMemberRepository.findByGroupIdAndUserId(1L, owingMember.getId()))
                .thenReturn(Optional.of(membershipOf(owingMember, GroupRole.MEMBER)));

        Expense expense = Expense.builder()
                .paidBy(admin)
                .amount(new BigDecimal("100.00"))
                .splits(List.of(ExpenseSplit.builder().user(owingMember).shareAmount(new BigDecimal("100.00")).build()))
                .build();
        when(expenseRepository.findByGroupId(1L)).thenReturn(List.of(expense));

        ApiException ex = assertThrows(ApiException.class,
                () -> groupService.removeMember(admin.getId(), 1L, owingMember.getId()));
        assertTrue(ex.getMessage().contains("outstanding balance"));
        assertTrue(ex.getMessage().contains("100"));
    }

    @Test
    void adminCanRemoveAMemberWithZeroBalance() {
        when(groupMemberRepository.findByGroupIdAndUserId(1L, admin.getId()))
                .thenReturn(Optional.of(membershipOf(admin, GroupRole.ADMIN)));
        when(groupMemberRepository.findByGroupIdAndUserId(1L, settledMember.getId()))
                .thenReturn(Optional.of(membershipOf(settledMember, GroupRole.MEMBER)));

        when(expenseRepository.findByGroupId(1L)).thenReturn(List.of());

        assertDoesNotThrow(() -> groupService.removeMember(admin.getId(), 1L, settledMember.getId()));
    }

    @Test
    void theGroupCreatorCanNeverBeRemoved() {
        when(groupMemberRepository.findByGroupIdAndUserId(1L, admin.getId()))
                .thenReturn(Optional.of(membershipOf(admin, GroupRole.ADMIN)));
        when(expenseRepository.findByGroupId(1L)).thenReturn(List.of());

        ApiException ex = assertThrows(ApiException.class,
                () -> groupService.removeMember(admin.getId(), 1L, admin.getId()));
        assertTrue(ex.getMessage().contains("creator"));
    }

    @Test
    void addingAMemberTriggersAnInviteEmail() {
        when(groupMemberRepository.existsByGroupIdAndUserId(1L, admin.getId())).thenReturn(true);
        when(groupMemberRepository.existsByGroupIdAndUserId(1L, settledMember.getId())).thenReturn(false);
        when(userRepository.findByEmail("settled@test.com")).thenReturn(Optional.of(settledMember));
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));

        groupService.addMember(admin.getId(), 1L, new com.splitease.backend.dto.GroupDtos.AddMemberRequest("settled@test.com"));

        Mockito.verify(notificationService).sendGroupInviteEmail(settledMember, group, admin);
    }

    private GroupMember membershipOf(User user, GroupRole role) {
        return GroupMember.builder().user(user).group(group).role(role).build();
    }
}
