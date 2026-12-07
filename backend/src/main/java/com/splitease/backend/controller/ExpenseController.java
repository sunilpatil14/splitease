package com.splitease.backend.controller;

import com.splitease.backend.dto.ExpenseDtos.*;
import com.splitease.backend.security.CurrentUserProvider;
import com.splitease.backend.service.ExpenseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/groups/{groupId}/expenses")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService expenseService;
    private final CurrentUserProvider currentUserProvider;

    @PostMapping
    public ResponseEntity<ExpenseResponse> createExpense(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long groupId,
            @Valid @RequestBody CreateExpenseRequest request
    ) {
        Long userId = currentUserProvider.resolveId(principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(expenseService.createExpense(userId, groupId, request));
    }

    @GetMapping
    public Page<ExpenseResponse> listExpenses(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long groupId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Long userId = currentUserProvider.resolveId(principal);
        Pageable pageable = PageRequest.of(page, size);
        return expenseService.listExpenses(userId, groupId, pageable);
    }

    @PutMapping("/{expenseId}")
    public ExpenseResponse updateExpense(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long groupId,
            @PathVariable Long expenseId,
            @Valid @RequestBody CreateExpenseRequest request
    ) {
        Long userId = currentUserProvider.resolveId(principal);
        return expenseService.updateExpense(userId, groupId, expenseId, request);
    }

    @DeleteMapping("/{expenseId}")
    public ResponseEntity<Void> deleteExpense(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long groupId,
            @PathVariable Long expenseId
    ) {
        Long userId = currentUserProvider.resolveId(principal);
        expenseService.deleteExpense(userId, groupId, expenseId);
        return ResponseEntity.noContent().build();
    }
}
