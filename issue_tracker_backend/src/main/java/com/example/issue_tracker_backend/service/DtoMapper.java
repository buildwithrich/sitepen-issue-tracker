package com.example.issue_tracker_backend.service;

import com.example.issue_tracker_backend.dto.*;
import com.example.issue_tracker_backend.entity.Issue;
import com.example.issue_tracker_backend.entity.IssueActivity;
import com.example.issue_tracker_backend.entity.IssueComment;
import com.example.issue_tracker_backend.entity.Project;
import com.example.issue_tracker_backend.entity.User;
import java.util.List;
import java.util.stream.Collectors;

public final class DtoMapper {
    private DtoMapper() {
    }

    public static UserDto toUserDto(User user) {
        if (user == null) {
            return null;
        }
        return new UserDto(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole());
    }

    public static ProjectDto toProjectDto(Project project) {
        return new ProjectDto(project.getId(), project.getName(), toUserDto(project.getOwner()), project.getCreatedAt());
    }

    public static IssueDto toIssueDto(Issue issue) {
        return new IssueDto(
                issue.getId(),
                issue.getProject().getId(),
                issue.getTitle(),
                issue.getStatus(),
                issue.getPriority(),
                toUserDto(issue.getAssignee()),
                toUserDto(issue.getReporter()),
                issue.getTags(),
                issue.getCreatedAt(),
                issue.getUpdatedAt()
        );
    }

    public static CommentDto toCommentDto(IssueComment comment) {
        return new CommentDto(comment.getId(), toUserDto(comment.getAuthor()), comment.getBody(), comment.getCreatedAt());
    }

    public static ActivityDto toActivityDto(IssueActivity activity) {
        return new ActivityDto(activity.getId(), toUserDto(activity.getActor()), activity.getType(), activity.getDetail(), activity.getCreatedAt());
    }

    public static IssueDetailDto toIssueDetailDto(Issue issue, List<IssueComment> comments, List<IssueActivity> activities) {
        return new IssueDetailDto(
                issue.getId(),
                issue.getProject().getId(),
                issue.getTitle(),
                issue.getDescription(),
                issue.getStatus(),
                issue.getPriority(),
                toUserDto(issue.getAssignee()),
                toUserDto(issue.getReporter()),
                issue.getTags(),
                issue.getCreatedAt(),
                issue.getUpdatedAt(),
                comments.stream().map(DtoMapper::toCommentDto).collect(Collectors.toList()),
                activities.stream().map(DtoMapper::toActivityDto).collect(Collectors.toList())
        );
    }
}
