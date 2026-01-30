package com.example.issue_tracker_backend.dto;

public record AuthResponse(String token, UserDto user) {
}
