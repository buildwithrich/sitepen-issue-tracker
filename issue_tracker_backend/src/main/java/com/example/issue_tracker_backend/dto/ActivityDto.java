package com.example.issue_tracker_backend.dto;

import com.example.issue_tracker_backend.entity.ActivityType;
import java.time.Instant;

public record ActivityDto(Long id, UserDto actor, ActivityType type, String detail, Instant createdAt) {
}
