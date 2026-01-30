package com.example.issue_tracker_backend.controller;

import com.example.issue_tracker_backend.dto.UserDto;
import com.example.issue_tracker_backend.repository.UserRepository;
import com.example.issue_tracker_backend.service.DtoMapper;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<UserDto>> listUsers() {
        List<UserDto> users = userRepository.findAll().stream().map(DtoMapper::toUserDto).toList();
        return ResponseEntity.ok(users);
    }
}
