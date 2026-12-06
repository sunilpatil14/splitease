package com.splitease.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ExpenseDtos {

    // One entry per member when splitType is PERCENTAGE, EXACT, or SHARES.
    // Ignored (can be omitted) when splitType is EQUAL.
    public record SplitInput(
            @NotNull Long userId,
            @NotNull @DecimalMin(value = "0", inclusive = true) BigDecimal value
    ) {}

    public record CreateExpenseRequest(
            @NotBlank @Size(max = 255) String description,
            @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
            @Size(max = 50) String category,
            @NotNull String splitType,   // EQUAL | PERCENTAGE | EXACT | SHARES
            LocalDate expenseDate,
            @Valid List<SplitInput> splits // required for PERCENTAGE / EXACT / SHARES
    ) {}

    public record ExpenseSplitResponse(
            Long userId,
            String fullName,
            BigDecimal shareAmount
    ) {}

    public record ExpenseResponse(
            Long id,
            Long groupId,
            Long paidByUserId,
            String paidByName,
            String description,
            BigDecimal amount,
            String category,
            String splitType,
            LocalDate expenseDate,
            LocalDateTime createdAt,
            List<ExpenseSplitResponse> splits
    ) {}
}
