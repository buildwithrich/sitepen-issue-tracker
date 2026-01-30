package com.example.issue_tracker_backend;

import com.example.issue_tracker_backend.dto.ProjectCreateRequest;
import com.example.issue_tracker_backend.dto.ProjectUpdateRequest;
import com.example.issue_tracker_backend.entity.Project;
import com.example.issue_tracker_backend.entity.User;
import com.example.issue_tracker_backend.entity.UserRole;
import com.example.issue_tracker_backend.repository.ProjectRepository;
import com.example.issue_tracker_backend.service.CurrentUserProvider;
import com.example.issue_tracker_backend.service.ProjectService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private CurrentUserProvider currentUserProvider;

    @InjectMocks
    private ProjectService projectService;

    @Test
    void createProject_usesCurrentUserAsOwner() {
        User owner = new User("owner@local", "hash", "Owner", UserRole.USER);
        when(currentUserProvider.getCurrentUser()).thenReturn(owner);

        ArgumentCaptor<Project> projectCaptor = ArgumentCaptor.forClass(Project.class);
        when(projectRepository.save(projectCaptor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        projectService.createProject(new ProjectCreateRequest("Platform"));

        Project saved = projectCaptor.getValue();
        assertThat(saved.getName()).isEqualTo("Platform");
        assertThat(saved.getOwner()).isSameAs(owner);
    }

    @Test
    void updateProject_ownerCanUpdate() {
        User owner = new User("owner@local", "hash", "Owner", UserRole.USER);
        ReflectionTestUtils.setField(owner, "id", 1L);
        Project project = new Project("Old", owner);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(currentUserProvider.getCurrentUser()).thenReturn(owner);

        projectService.updateProject(10L, new ProjectUpdateRequest("New"));

        assertThat(project.getName()).isEqualTo("New");
    }

    @Test
    void updateProject_nonOwnerThrows() {
        User owner = new User("owner@local", "hash", "Owner", UserRole.USER);
        User outsider = new User("outsider@local", "hash", "Outsider", UserRole.USER);
        ReflectionTestUtils.setField(owner, "id", 1L);
        ReflectionTestUtils.setField(outsider, "id", 2L);
        Project project = new Project("Project", owner);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(currentUserProvider.getCurrentUser()).thenReturn(outsider);

        assertThatThrownBy(() -> projectService.updateProject(10L, new ProjectUpdateRequest("New")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Not authorized");
    }

    @Test
    void deleteProject_adminCanDelete() {
        User owner = new User("owner@local", "hash", "Owner", UserRole.USER);
        User admin = new User("admin@local", "hash", "Admin", UserRole.ADMIN);
        Project project = new Project("Project", owner);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(currentUserProvider.getCurrentUser()).thenReturn(admin);

        projectService.deleteProject(10L);

        verify(projectRepository).delete(project);
    }

    @Test
    void listProjects_returnsDtos() {
        User owner = new User("owner@local", "hash", "Owner", UserRole.USER);
        Project project = new Project("Project", owner);
        when(projectRepository.findAll()).thenReturn(List.of(project));

        var result = projectService.listProjects();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Project");
        assertThat(result.get(0).owner().email()).isEqualTo("owner@local");
    }

    @Test
    void getProject_throwsWhenMissing() {
        when(projectRepository.findWithOwnerById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.getProject(99L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Project not found");
    }
}
