package com.example.issue_tracker_backend.dto;

import java.time.Instant;

public record CommentDto(Long id, UserDto author, String body, Instant createdAt) {
}
