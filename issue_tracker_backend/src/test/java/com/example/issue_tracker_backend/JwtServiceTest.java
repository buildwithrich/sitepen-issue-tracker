package com.example.issue_tracker_backend;

import com.example.issue_tracker_backend.entity.User;
import com.example.issue_tracker_backend.entity.UserRole;
import com.example.issue_tracker_backend.security.JwtProperties;
import com.example.issue_tracker_backend.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {
    @Test
    void generateAndParseToken() {
        JwtProperties properties = new JwtProperties("test-secret-key-32-bytes-minimum", "issue-tracker-test", 3600);
        JwtService jwtService = new JwtService(properties);

        User user = new User("user@local", "hash", "User", UserRole.ADMIN);
        ReflectionTestUtils.setField(user, "id", 7L);

        String token = jwtService.generateToken(user);
        var claims = jwtService.parseToken(token);

        assertThat(claims.getSubject()).isEqualTo("7");
        assertThat(claims.get("email", String.class)).isEqualTo("user@local");
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
        assertThat(claims.getIssuer()).isEqualTo("issue-tracker-test");
    }
}
