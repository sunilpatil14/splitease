package com.splitease.backend.service;

import com.splitease.backend.dto.GroupDtos.*;
import com.splitease.backend.entity.Group;
import com.splitease.backend.entity.GroupMember;
import com.splitease.backend.entity.GroupRole;
import com.splitease.backend.entity.User;
import com.splitease.backend.exception.ApiException;
import com.splitease.backend.repository.GroupMemberRepository;
import com.splitease.backend.repository.GroupRepository;
import com.splitease.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;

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

        group.getMembers().add(ownerMembership);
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
        group.getMembers().add(member);

        return toResponse(group);
    }

    // --- helpers used by other services too (Expense creation needs this check) ---

    public void assertIsMember(Long groupId, Long userId) {
        if (!groupMemberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new ApiException("You are not a member of this group", HttpStatus.FORBIDDEN);
        }
    }

    public Group getGroupOrThrow(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ApiException("Group not found", HttpStatus.NOT_FOUND));
    }

    private User getUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND));
    }

    private GroupResponse toResponse(Group group) {
        List<GroupMemberResponse> memberResponses = group.getMembers().stream()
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