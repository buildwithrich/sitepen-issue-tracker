package com.example.issue_tracker_backend.repository;

import com.example.issue_tracker_backend.entity.Issue;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.domain.Specification;

public interface IssueRepository extends JpaRepository<Issue, Long>, JpaSpecificationExecutor<Issue> {
    @EntityGraph(attributePaths = {"project", "assignee", "reporter", "tags"})
    Optional<Issue> findWithRelationsById(Long id);

    @EntityGraph(attributePaths = {"project", "assignee", "reporter", "tags"})
    Page<Issue> findAll(Specification<Issue> spec, Pageable pageable);
}
