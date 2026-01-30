package com.example.issue_tracker_backend.dto;

import com.example.issue_tracker_backend.entity.IssuePriority;
import com.example.issue_tracker_backend.entity.IssueStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record IssueCreateRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank String description,
        @NotNull IssueStatus status,
        @NotNull IssuePriority priority,
        Long assigneeId,
        Set<String> tags
) {
}
