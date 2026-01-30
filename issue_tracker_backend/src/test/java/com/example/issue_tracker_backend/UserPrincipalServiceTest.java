package com.example.issue_tracker_backend;

import com.example.issue_tracker_backend.entity.User;
import com.example.issue_tracker_backend.entity.UserRole;
import com.example.issue_tracker_backend.repository.UserRepository;
import com.example.issue_tracker_backend.security.UserPrincipalService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserPrincipalServiceTest {
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserPrincipalService userPrincipalService;

    @Test
    void loadUserByUsername_returnsUserDetails() {
        User user = new User("user@local", "hash", "User", UserRole.USER);
        when(userRepository.findByEmail("user@local")).thenReturn(Optional.of(user));

        var principal = userPrincipalService.loadUserByUsername("user@local");

        assertThat(principal.getUsername()).isEqualTo("user@local");
    }

    @Test
    void loadUserByUsername_missing_throws() {
        when(userRepository.findByEmail("missing@local")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userPrincipalService.loadUserByUsername("missing@local"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void loadUserById_returnsUserDetails() {
        User user = new User("user@local", "hash", "User", UserRole.USER);
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));

        var principal = userPrincipalService.loadUserById(5L);

        assertThat(principal.getUsername()).isEqualTo("user@local");
    }

    @Test
    void loadUserById_missing_throws() {
        when(userRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userPrincipalService.loadUserById(5L))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
