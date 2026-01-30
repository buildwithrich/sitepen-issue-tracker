package com.example.issue_tracker_backend.service;

import com.example.issue_tracker_backend.dto.ProjectCreateRequest;
import com.example.issue_tracker_backend.dto.ProjectDto;
import com.example.issue_tracker_backend.dto.ProjectUpdateRequest;
import com.example.issue_tracker_backend.entity.Project;
import com.example.issue_tracker_backend.entity.User;
import com.example.issue_tracker_backend.entity.UserRole;
import com.example.issue_tracker_backend.repository.ProjectRepository;
import jakarta.transaction.Transactional;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ProjectService {
    private final ProjectRepository projectRepository;
    private final CurrentUserProvider currentUserProvider;

    public ProjectService(ProjectRepository projectRepository, CurrentUserProvider currentUserProvider) {
        this.projectRepository = projectRepository;
        this.currentUserProvider = currentUserProvider;
    }

    public List<ProjectDto> listProjects() {
        return projectRepository.findAll().stream().map(DtoMapper::toProjectDto).toList();
    }

    public ProjectDto getProject(Long id) {
        Project project = projectRepository.findWithOwnerById(id)
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        return DtoMapper.toProjectDto(project);
    }

    @Transactional
    public ProjectDto createProject(ProjectCreateRequest request) {
        User user = currentUserProvider.getCurrentUser();
        Project project = new Project(request.name(), user);
        projectRepository.save(project);
        return DtoMapper.toProjectDto(project);
    }

    @Transactional
    public ProjectDto updateProject(Long id, ProjectUpdateRequest request) {
        Project project = projectRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Project not found"));
        assertOwnerOrAdmin(project);
        project.setName(request.name());
        return DtoMapper.toProjectDto(project);
    }

    @Transactional
    public void deleteProject(Long id) {
        Project project = projectRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Project not found"));
        assertOwnerOrAdmin(project);
        projectRepository.delete(project);
    }

    private void assertOwnerOrAdmin(Project project) {
        User user = currentUserProvider.getCurrentUser();
        if (user.getRole() == UserRole.ADMIN) {
            return;
        }
        if (!project.getOwner().getId().equals(user.getId())) {
            throw new IllegalArgumentException("Not authorized to modify this project");
        }
    }
}
