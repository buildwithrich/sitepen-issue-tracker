package com.example.issue_tracker_backend.service;

import com.example.issue_tracker_backend.entity.Issue;
import com.example.issue_tracker_backend.entity.IssuePriority;
import com.example.issue_tracker_backend.entity.IssueStatus;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.SetJoin;
import org.springframework.data.jpa.domain.Specification;

public final class IssueSpecifications {
    private IssueSpecifications() {
    }

    public static Specification<Issue> hasProjectId(Long projectId) {
        return (root, query, cb) -> cb.equal(root.get("project").get("id"), projectId);
    }

    public static Specification<Issue> hasStatus(IssueStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Issue> hasPriority(IssuePriority priority) {
        return (root, query, cb) -> cb.equal(root.get("priority"), priority);
    }

    public static Specification<Issue> hasAssigneeId(Long assigneeId) {
        return (root, query, cb) -> cb.equal(root.get("assignee").get("id"), assigneeId);
    }

    public static Specification<Issue> hasTag(String tag) {
        return (root, query, cb) -> {
            SetJoin<Issue, String> join = root.joinSet("tags", JoinType.LEFT);
            query.distinct(true);
            return cb.equal(cb.lower(join), tag.toLowerCase());
        };
    }

    public static Specification<Issue> titleContains(String text) {
        return (root, query, cb) -> cb.like(cb.lower(root.get("title")), "%" + text.toLowerCase() + "%");
    }
}
