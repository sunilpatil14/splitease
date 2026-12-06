package com.splitease.backend.controller;

import com.splitease.backend.dto.GroupDtos.*;
import com.splitease.backend.security.CurrentUserProvider;
import com.splitease.backend.service.GroupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
public class GroupController {

    private final GroupService groupService;
    private final CurrentUserProvider currentUserProvider;

    @PostMapping
    public ResponseEntity<GroupResponse> createGroup(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody CreateGroupRequest request
    ) {
        Long userId = currentUserProvider.resolveId(principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(groupService.createGroup(userId, request));
    }

    @GetMapping
    public List<GroupResponse> listMyGroups(@AuthenticationPrincipal UserDetails principal) {
        Long userId = currentUserProvider.resolveId(principal);
        return groupService.listGroupsForUser(userId);
    }

    @GetMapping("/{groupId}")
    public GroupResponse getGroup(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long groupId
    ) {
        Long userId = currentUserProvider.resolveId(principal);
        return groupService.getGroup(userId, groupId);
    }

    @PostMapping("/{groupId}/members")
    public GroupResponse addMember(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long groupId,
            @Valid @RequestBody AddMemberRequest request
    ) {
        Long userId = currentUserProvider.resolveId(principal);
        return groupService.addMember(userId, groupId, request);
    }

    @DeleteMapping("/{groupId}/members/{targetUserId}")
    public GroupResponse removeMember(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long groupId,
            @PathVariable Long targetUserId
    ) {
        Long userId = currentUserProvider.resolveId(principal);
        return groupService.removeMember(userId, groupId, targetUserId);
    }
}
