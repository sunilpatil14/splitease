package com.splitease.backend.controller;

import com.splitease.backend.dto.BalanceDtos.*;
import com.splitease.backend.security.CurrentUserProvider;
import com.splitease.backend.service.BalanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/groups/{groupId}")
@RequiredArgsConstructor
public class BalanceController {

    private final BalanceService balanceService;
    private final CurrentUserProvider currentUserProvider;

    @GetMapping("/balances")
    public GroupBalancesResponse getBalances(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long groupId
    ) {
        Long userId = currentUserProvider.resolveId(principal);
        return balanceService.getBalances(userId, groupId);
    }

    @GetMapping("/settlements")
    public GroupSettlementResponse getSettlements(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long groupId
    ) {
        Long userId = currentUserProvider.resolveId(principal);
        return balanceService.getSettlement(userId, groupId);
    }
}
