package com.example.issue_tracker_backend.dto;

import java.time.Instant;

public record ProjectDto(Long id, String name, UserDto owner, Instant createdAt) {
}
