package com.splitease.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public class GroupDtos {

    public record CreateGroupRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 500) String description
    ) {}

    public record AddMemberRequest(
            @NotBlank String email
    ) {}

    public record GroupMemberResponse(
            Long userId,
            String fullName,
            String email,
            String role
    ) {}

    public record GroupResponse(
            Long id,
            String name,
            String description,
            Long createdByUserId,
            LocalDateTime createdAt,
            List<GroupMemberResponse> members
    ) {}
}
