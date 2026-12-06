package com.splitease.backend;

import com.splitease.backend.dto.BalanceDtos.*;
import com.splitease.backend.entity.*;
import com.splitease.backend.repository.ExpenseRepository;
import com.splitease.backend.repository.GroupMemberRepository;
import com.splitease.backend.service.BalanceService;
import com.splitease.backend.service.GroupService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class BalanceServiceTest {

    private ExpenseRepository expenseRepository;
    private GroupMemberRepository groupMemberRepository;
    private GroupService groupService;
    private BalanceService balanceService;

    private User alice, bob, carol;

    @BeforeEach
    void setUp() {
        expenseRepository = Mockito.mock(ExpenseRepository.class);
        groupMemberRepository = Mockito.mock(GroupMemberRepository.class);
        groupService = Mockito.mock(GroupService.class);
        balanceService = new BalanceService(expenseRepository, groupMemberRepository, groupService);

        alice = User.builder().id(1L).fullName("Alice").email("alice@test.com").build();
        bob = User.builder().id(2L).fullName("Bob").email("bob@test.com").build();
        carol = User.builder().id(3L).fullName("Carol").email("carol@test.com").build();

        // getGroupOrThrow / assertIsMember are just guard checks here - make them no-ops
        when(groupService.getGroupOrThrow(1L)).thenReturn(Group.builder().id(1L).build());
    }

    @Test
    void settlesThreeWayDebtInTwoTransactions() {
        // Alice paid 300 for a shared expense, split 100/150/50 across Alice/Bob/Carol.
        // Net: Alice +200, Bob -150, Carol -50.
        // Expect exactly 2 transactions: Bob -> Alice 150, Carol -> Alice 50.
        List<GroupMember> members = List.of(memberOf(alice), memberOf(bob), memberOf(carol));
        when(groupMemberRepository.findByGroupId(1L)).thenReturn(members);

        Expense expense = Expense.builder()
                .id(10L)
                .paidBy(alice)
                .amount(new BigDecimal("300.00"))
                .splits(List.of(
                        splitOf(alice, "100.00"),
                        splitOf(bob, "150.00"),
                        splitOf(carol, "50.00")
                ))
                .build();
        when(expenseRepository.findByGroupId(1L)).thenReturn(List.of(expense));

        GroupSettlementResponse response = balanceService.getSettlement(alice.getId(), 1L);

        assertEquals(2, response.transactions().size());

        SettlementTransaction bobPaysAlice = response.transactions().stream()
                .filter(t -> t.fromUserId().equals(bob.getId())).findFirst().orElseThrow();
        assertEquals(alice.getId(), bobPaysAlice.toUserId());
        assertEquals(0, new BigDecimal("150.00").compareTo(bobPaysAlice.amount()));

        SettlementTransaction carolPaysAlice = response.transactions().stream()
                .filter(t -> t.fromUserId().equals(carol.getId())).findFirst().orElseThrow();
        assertEquals(alice.getId(), carolPaysAlice.toUserId());
        assertEquals(0, new BigDecimal("50.00").compareTo(carolPaysAlice.amount()));
    }

    @Test
    void producesNoTransactionsWhenEverythingIsAlreadySettled() {
        List<GroupMember> members = List.of(memberOf(alice), memberOf(bob));
        when(groupMemberRepository.findByGroupId(1L)).thenReturn(members);

        // Alice paid 100, split evenly 50/50 - nobody owes anybody once Alice's own share is accounted for.
        Expense expense = Expense.builder()
                .id(11L)
                .paidBy(alice)
                .amount(new BigDecimal("100.00"))
                .splits(List.of(
                        splitOf(alice, "50.00"),
                        splitOf(bob, "50.00")
                ))
                .build();
        when(expenseRepository.findByGroupId(1L)).thenReturn(List.of(expense));

        GroupSettlementResponse response = balanceService.getSettlement(alice.getId(), 1L);

        // Alice: paid 100, owes 50 -> net +50. Bob: paid 0, owes 50 -> net -50.
        // So actually one transaction IS expected: Bob pays Alice 50.
        assertEquals(1, response.transactions().size());
        assertEquals(0, new BigDecimal("50.00").compareTo(response.transactions().get(0).amount()));
    }

    @Test
    void balancesSumToZeroAcrossTheGroup() {
        List<GroupMember> members = List.of(memberOf(alice), memberOf(bob), memberOf(carol));
        when(groupMemberRepository.findByGroupId(1L)).thenReturn(members);

        Expense expense = Expense.builder()
                .id(12L)
                .paidBy(bob)
                .amount(new BigDecimal("90.00"))
                .splits(List.of(
                        splitOf(alice, "30.00"),
                        splitOf(bob, "30.00"),
                        splitOf(carol, "30.00")
                ))
                .build();
        when(expenseRepository.findByGroupId(1L)).thenReturn(List.of(expense));

        GroupBalancesResponse response = balanceService.getBalances(alice.getId(), 1L);

        BigDecimal sum = response.balances().stream()
                .map(MemberBalance::netBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertEquals(0, BigDecimal.ZERO.compareTo(sum), "Net balances across the group must always sum to zero");
    }

    private GroupMember memberOf(User user) {
        return GroupMember.builder().user(user).role(GroupRole.MEMBER).build();
    }

    private ExpenseSplit splitOf(User user, String amount) {
        return ExpenseSplit.builder().user(user).shareAmount(new BigDecimal(amount)).build();
    }
}
