package com.splitease.backend.security;

import com.splitease.backend.entity.User;
import com.splitease.backend.exception.ApiException;
import com.splitease.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentUserProvider {

    private final UserRepository userRepository;

    // The JWT filter authenticates by email (see AppUserDetailsService), so we resolve
    // the numeric user id from it here once per request rather than re-deriving it
    // in every controller.
    public Long resolveId(UserDetails principal) {
        User user = userRepository.findByEmail(principal.getUsername())
                .orElseThrow(() -> new ApiException("Authenticated user not found", HttpStatus.UNAUTHORIZED));
        return user.getId();
    }
}
