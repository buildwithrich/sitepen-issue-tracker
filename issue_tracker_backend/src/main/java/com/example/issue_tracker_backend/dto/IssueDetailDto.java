package com.example.issue_tracker_backend.dto;

import com.example.issue_tracker_backend.entity.IssuePriority;
import com.example.issue_tracker_backend.entity.IssueStatus;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record IssueDetailDto(
        Long id,
        Long projectId,
        String title,
        String description,
        IssueStatus status,
        IssuePriority priority,
        UserDto assignee,
        UserDto reporter,
        Set<String> tags,
        Instant createdAt,
        Instant updatedAt,
        List<CommentDto> comments,
        List<ActivityDto> activities
) {
}
