package com.example.issue_tracker_backend.dto;

import com.example.issue_tracker_backend.entity.UserRole;

public record UserDto(Long id, String email, String displayName, UserRole role) {
}
