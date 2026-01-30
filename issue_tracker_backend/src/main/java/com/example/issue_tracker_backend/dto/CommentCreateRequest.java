package com.example.issue_tracker_backend.dto;

import jakarta.validation.constraints.NotBlank;

public record CommentCreateRequest(
        @NotBlank String body
) {
}
