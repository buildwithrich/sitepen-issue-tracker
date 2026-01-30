package com.example.issue_tracker_backend.repository;

import com.example.issue_tracker_backend.entity.Project;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    @EntityGraph(attributePaths = "owner")
    List<Project> findAll();

    @EntityGraph(attributePaths = "owner")
    Optional<Project> findWithOwnerById(Long id);
}
