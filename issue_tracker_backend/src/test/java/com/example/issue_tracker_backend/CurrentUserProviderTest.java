package com.example.issue_tracker_backend;

import com.example.issue_tracker_backend.entity.User;
import com.example.issue_tracker_backend.entity.UserRole;
import com.example.issue_tracker_backend.security.UserPrincipal;
import com.example.issue_tracker_backend.service.CurrentUserProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrentUserProviderTest {
    private final CurrentUserProvider provider = new CurrentUserProvider();

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCurrentUser_returnsUser() {
        User user = new User("user@local", "hash", "User", UserRole.USER);
        UserPrincipal principal = new UserPrincipal(user);
        var auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);

        User current = provider.getCurrentUser();

        assertThat(current.getEmail()).isEqualTo("user@local");
    }

    @Test
    void getCurrentUser_withoutAuth_throws() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(provider::getCurrentUser)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No authenticated user");
    }
}
