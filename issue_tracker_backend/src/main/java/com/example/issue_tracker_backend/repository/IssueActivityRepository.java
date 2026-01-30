package com.example.issue_tracker_backend.repository;

import com.example.issue_tracker_backend.entity.IssueActivity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IssueActivityRepository extends JpaRepository<IssueActivity, Long> {
    List<IssueActivity> findByIssueIdOrderByCreatedAtAsc(Long issueId);
}
