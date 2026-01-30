package com.example.issue_tracker_backend;

import com.example.issue_tracker_backend.dto.LoginRequest;
import com.example.issue_tracker_backend.dto.SignupRequest;
import com.example.issue_tracker_backend.entity.User;
import com.example.issue_tracker_backend.entity.UserRole;
import com.example.issue_tracker_backend.repository.UserRepository;
import com.example.issue_tracker_backend.security.JwtService;
import com.example.issue_tracker_backend.service.AuthService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void signup_rejectsDuplicateEmail() {
        when(userRepository.findByEmail("dup@local")).thenReturn(Optional.of(new User("dup@local", "hash", "Dup", UserRole.USER)));

        SignupRequest request = new SignupRequest("dup@local", "password123", "Dup");

        assertThatThrownBy(() -> authService.signup(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Email already in use");
    }

    @Test
    void signup_encodesPassword_andReturnsToken() {
        when(userRepository.findByEmail("new@local")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(jwtService.generateToken(any(User.class))).thenReturn("token");

        SignupRequest request = new SignupRequest("new@local", "password123", "New User");
        var response = authService.signup(request);

        assertThat(response.token()).isEqualTo("token");
        assertThat(response.user().email()).isEqualTo("new@local");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("hashed");
    }

    @Test
    void login_authenticates_andReturnsToken() {
        User user = new User("user@local", "hash", "User", UserRole.USER);
        when(userRepository.findByEmail("user@local")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("token");

        LoginRequest request = new LoginRequest("user@local", "password123");
        var response = authService.login(request);

        verify(authenticationManager).authenticate(new UsernamePasswordAuthenticationToken("user@local", "password123"));
        assertThat(response.token()).isEqualTo("token");
    }
}
