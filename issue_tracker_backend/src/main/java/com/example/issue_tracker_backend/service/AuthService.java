package com.example.issue_tracker_backend.service;

import com.example.issue_tracker_backend.dto.AuthResponse;
import com.example.issue_tracker_backend.dto.LoginRequest;
import com.example.issue_tracker_backend.dto.SignupRequest;
import com.example.issue_tracker_backend.entity.User;
import com.example.issue_tracker_backend.entity.UserRole;
import com.example.issue_tracker_backend.repository.UserRepository;
import com.example.issue_tracker_backend.security.JwtService;
import jakarta.transaction.Transactional;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        userRepository.findByEmail(request.email()).ifPresent(user -> {
            throw new IllegalArgumentException("Email already in use");
        });
        User user = new User(request.email(), passwordEncoder.encode(request.password()), request.displayName(), UserRole.USER);
        userRepository.save(user);
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, DtoMapper.toUserDto(user));
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, DtoMapper.toUserDto(user));
    }
}
