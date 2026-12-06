package com.splitease.backend.controller;

import com.splitease.backend.dto.UserResponse;
import com.splitease.backend.entity.User;
import com.splitease.backend.exception.ApiException;
import com.splitease.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    // Protected route: requires a valid access token in the Authorization header.
    // This is how the frontend confirms "who am I" after login / on app load.
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal UserDetails principal) {
        User user = userRepository.findByEmail(principal.getUsername())
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND));

        return new UserResponse(user.getId(), user.getFullName(), user.getEmail());
    }
}
