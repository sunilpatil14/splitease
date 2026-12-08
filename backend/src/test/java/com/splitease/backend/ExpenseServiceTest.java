package com.splitease.backend;

import com.splitease.backend.dto.ExpenseDtos.*;
import com.splitease.backend.entity.*;
import com.splitease.backend.exception.ApiException;
import com.splitease.backend.repository.ExpenseRepository;
import com.splitease.backend.repository.GroupMemberRepository;
import com.splitease.backend.repository.UserRepository;
import com.splitease.backend.service.ExpenseService;
import com.splitease.backend.service.GroupService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExpenseServiceTest {

    private ExpenseRepository expenseRepository;
    private GroupMemberRepository groupMemberRepository;
    private UserRepository userRepository;
    private GroupService groupService;
    private ExpenseService expenseService;

    private User alice, bob, carol;
    private Group group;

    @BeforeEach
    void setUp() {
        expenseRepository = Mockito.mock(ExpenseRepository.class);
        groupMemberRepository = Mockito.mock(GroupMemberRepository.class);
        userRepository = Mockito.mock(UserRepository.class);
        groupService = Mockito.mock(GroupService.class);
        expenseService = new ExpenseService(expenseRepository, groupMemberRepository, userRepository, groupService);

        alice = User.builder().id(1L).fullName("Alice").email("alice@test.com").build();
        bob = User.builder().id(2L).fullName("Bob").email("bob@test.com").build();
        carol = User.builder().id(3L).fullName("Carol").email("carol@test.com").build();
        group = Group.builder().id(1L).name("Test Group").build();

        when(groupService.getGroupOrThrow(1L)).thenReturn(group);
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(userRepository.findById(2L)).thenReturn(Optional.of(bob));
        when(userRepository.findById(3L)).thenReturn(Optional.of(carol));

        List<GroupMember> members = List.of(memberOf(alice), memberOf(bob), memberOf(carol));
        when(groupMemberRepository.findByGroupId(1L)).thenReturn(members);

        // save() just returns whatever was passed in, like a real repository would after persisting
        when(expenseRepository.save(any(Expense.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void equalSplitDividesEvenlyAndDistributesLeftoverPaiseToFirstMembers() {
        // 100 / 3 members = 33.33 each with 0.01 left over -> first member gets the extra paisa
        CreateExpenseRequest request = new CreateExpenseRequest(
                "Lunch", new BigDecimal("100.00"), "FOOD", "EQUAL", null, null
        );

        ExpenseResponse response = expenseService.createExpense(1L, 1L, request);

        BigDecimal total = response.splits().stream()
                .map(ExpenseSplitResponse::shareAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertEquals(0, new BigDecimal("100.00").compareTo(total), "Splits must sum to exactly the total amount");
        assertEquals(3, response.splits().size());

        long countThirtyFour = response.splits().stream()
                .filter(s -> s.shareAmount().compareTo(new BigDecimal("33.34")) == 0)
                .count();
        assertEquals(1, countThirtyFour, "Exactly one member should absorb the leftover paisa");
    }

    @Test
    void exactSplitRejectsAmountsThatDontAddUp() {
        CreateExpenseRequest request = new CreateExpenseRequest(
                "Cab", new BigDecimal("500.00"), "TRANSPORT", "EXACT", null,
                List.of(new SplitInput(1L, new BigDecimal("100")), new SplitInput(2L, new BigDecimal("100")))
        );

        ApiException ex = assertThrows(ApiException.class, () -> expenseService.createExpense(1L, 1L, request));
        assertTrue(ex.getMessage().contains("add up"));
    }

    @Test
    void percentageSplitLastMemberAbsorbsRoundingRemainder() {
        CreateExpenseRequest request = new CreateExpenseRequest(
                "Groceries", new BigDecimal("100.00"), "FOOD", "PERCENTAGE", null,
                List.of(
                        new SplitInput(1L, new BigDecimal("33.33")),
                        new SplitInput(2L, new BigDecimal("33.33")),
                        new SplitInput(3L, new BigDecimal("33.34"))
                )
        );

        ExpenseResponse response = expenseService.createExpense(1L, 1L, request);

        BigDecimal total = response.splits().stream()
                .map(ExpenseSplitResponse::shareAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertEquals(0, new BigDecimal("100.00").compareTo(total));
    }

    @Test
    void sharesSplitDistributesProportionally() {
        // 2 shares vs 1 share on a 300 bill -> 200 / 100
        CreateExpenseRequest request = new CreateExpenseRequest(
                "Rent", new BigDecimal("300.00"), "RENT", "SHARES", null,
                List.of(new SplitInput(1L, new BigDecimal("2")), new SplitInput(2L, new BigDecimal("1")))
        );

        ExpenseResponse response = expenseService.createExpense(1L, 1L, request);

        BigDecimal aliceShare = response.splits().stream()
                .filter(s -> s.userId().equals(1L)).findFirst().orElseThrow().shareAmount();
        BigDecimal bobShare = response.splits().stream()
                .filter(s -> s.userId().equals(2L)).findFirst().orElseThrow().shareAmount();

        assertEquals(0, new BigDecimal("200.00").compareTo(aliceShare));
        assertEquals(0, new BigDecimal("100.00").compareTo(bobShare));
    }

    @Test
    void rejectsInvalidSplitType() {
        CreateExpenseRequest request = new CreateExpenseRequest(
                "Bad", new BigDecimal("50.00"), "FOOD", "NOT_A_REAL_TYPE", null, null
        );

        assertThrows(ApiException.class, () -> expenseService.createExpense(1L, 1L, request));
    }

    private GroupMember memberOf(User user) {
        return GroupMember.builder().user(user).group(group).role(GroupRole.MEMBER).build();
    }
}
