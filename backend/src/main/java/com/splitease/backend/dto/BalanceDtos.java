package com.splitease.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public class BalanceDtos {

    // Positive netBalance = this member is owed money overall.
    // Negative netBalance = this member owes money overall.
    public record MemberBalance(
            Long userId,
            String fullName,
            BigDecimal totalPaid,
            BigDecimal totalOwed,
            BigDecimal netBalance
    ) {}

    public record GroupBalancesResponse(
            Long groupId,
            List<MemberBalance> balances
    ) {}

    // One suggested payment: fromUser pays toUser this amount to help settle the group.
    public record SettlementTransaction(
            Long fromUserId,
            String fromUserName,
            Long toUserId,
            String toUserName,
            BigDecimal amount
    ) {}

    public record GroupSettlementResponse(
            Long groupId,
            List<SettlementTransaction> transactions
    ) {}
}
