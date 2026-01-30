package com.example.issue_tracker_backend;

import com.example.issue_tracker_backend.dto.IssueCreateRequest;
import com.example.issue_tracker_backend.dto.IssueUpdateRequest;
import com.example.issue_tracker_backend.entity.*;
import com.example.issue_tracker_backend.repository.IssueActivityRepository;
import com.example.issue_tracker_backend.repository.IssueCommentRepository;
import com.example.issue_tracker_backend.repository.IssueRepository;
import com.example.issue_tracker_backend.repository.ProjectRepository;
import com.example.issue_tracker_backend.repository.UserRepository;
import com.example.issue_tracker_backend.service.CurrentUserProvider;
import com.example.issue_tracker_backend.service.IssueService;
import com.example.issue_tracker_backend.websocket.IssueEventPublisher;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.mockito.ArgumentMatchers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IssueServiceTest {
    @Mock
    private IssueRepository issueRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private IssueCommentRepository commentRepository;
    @Mock
    private IssueActivityRepository activityRepository;
    @Mock
    private CurrentUserProvider currentUserProvider;
    @Mock
    private IssueEventPublisher eventPublisher;

    @InjectMocks
    private IssueService issueService;

    @Captor
    private ArgumentCaptor<IssueActivity> activityCaptor;
    @Captor
    private ArgumentCaptor<Issue> issueCaptor;

    @Test
    void updateIssue_recordsStatusChange() {
        User owner = new User("owner@local", "hash", "Owner", UserRole.USER);
        ReflectionTestUtils.setField(owner, "id", 1L);
        Project project = new Project("Project", owner);
        Issue issue = new Issue(project, "Title", "Desc", IssueStatus.OPEN, IssuePriority.MEDIUM, null, owner);
        ReflectionTestUtils.setField(issue, "id", 1L);

        when(issueRepository.findWithRelationsById(1L)).thenReturn(Optional.of(issue));
        when(commentRepository.findByIssueIdOrderByCreatedAtAsc(1L)).thenReturn(List.of());
        when(activityRepository.findByIssueIdOrderByCreatedAtAsc(1L)).thenReturn(List.of());
        when(currentUserProvider.getCurrentUser()).thenReturn(owner);

        IssueUpdateRequest request = new IssueUpdateRequest(
                "Title",
                "Desc",
                IssueStatus.IN_PROGRESS,
                IssuePriority.HIGH,
                null,
                Set.of("backend")
        );

        issueService.updateIssue(1L, request);

        verify(activityRepository, atLeastOnce()).save(activityCaptor.capture());
        boolean hasStatusChange = activityCaptor.getAllValues().stream()
                .anyMatch(activity -> activity.getType() == ActivityType.STATUS_CHANGED);
        assertThat(hasStatusChange).isTrue();
    }

    @Test
    void createIssue_normalizesTags_andCreatesActivity() {
        User reporter = new User("reporter@local", "hash", "Reporter", UserRole.USER);
        User assignee = new User("assignee@local", "hash", "Assignee", UserRole.USER);
        Project project = new Project("Project", reporter);

        when(projectRepository.findById(99L)).thenReturn(Optional.of(project));
        when(userRepository.findById(42L)).thenReturn(Optional.of(assignee));
        when(currentUserProvider.getCurrentUser()).thenReturn(reporter);

        when(issueRepository.save(issueCaptor.capture())).thenAnswer(invocation -> {
            Issue saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });
        when(issueRepository.findWithRelationsById(1L)).thenAnswer(invocation -> {
            Issue saved = issueCaptor.getValue();
            return Optional.of(saved);
        });
        when(commentRepository.findByIssueIdOrderByCreatedAtAsc(1L)).thenReturn(List.of());
        when(activityRepository.findByIssueIdOrderByCreatedAtAsc(1L)).thenReturn(List.of());

        IssueCreateRequest request = new IssueCreateRequest(
                "Login fails",
                "Users cannot login.",
                IssueStatus.OPEN,
                IssuePriority.HIGH,
                42L,
                Set.of("  Frontend ", "BUG", " ")
        );

        issueService.createIssue(99L, request);

        Issue saved = issueCaptor.getValue();
        assertThat(saved.getTags()).containsExactlyInAnyOrder("frontend", "bug");

        verify(activityRepository, atLeastOnce()).save(activityCaptor.capture());
        boolean hasCreated = activityCaptor.getAllValues().stream()
                .anyMatch(activity -> activity.getType() == ActivityType.CREATED);
        assertThat(hasCreated).isTrue();
    }

    @Test
    void updateIssue_unauthorizedUser_throws() {
        User owner = new User("owner@local", "hash", "Owner", UserRole.USER);
        User outsider = new User("outsider@local", "hash", "Outsider", UserRole.USER);
        ReflectionTestUtils.setField(owner, "id", 1L);
        ReflectionTestUtils.setField(outsider, "id", 2L);
        Project project = new Project("Project", owner);
        Issue issue = new Issue(project, "Title", "Desc", IssueStatus.OPEN, IssuePriority.MEDIUM, null, owner);
        ReflectionTestUtils.setField(issue, "id", 1L);

        when(issueRepository.findWithRelationsById(1L)).thenReturn(Optional.of(issue));
        when(currentUserProvider.getCurrentUser()).thenReturn(outsider);

        IssueUpdateRequest request = new IssueUpdateRequest(
                "Title",
                "Desc",
                IssueStatus.IN_PROGRESS,
                IssuePriority.HIGH,
                null,
                Set.of("backend")
        );

        assertThatThrownBy(() -> issueService.updateIssue(1L, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Not authorized");
    }

    @Test
    void addComment_createsCommentAndActivity() {
        User reporter = new User("reporter@local", "hash", "Reporter", UserRole.USER);
        Project project = new Project("Project", reporter);
        Issue issue = new Issue(project, "Title", "Desc", IssueStatus.OPEN, IssuePriority.MEDIUM, null, reporter);
        ReflectionTestUtils.setField(issue, "id", 5L);

        when(issueRepository.findWithRelationsById(5L)).thenReturn(Optional.of(issue));
        when(commentRepository.findByIssueIdOrderByCreatedAtAsc(5L)).thenReturn(List.of());
        when(activityRepository.findByIssueIdOrderByCreatedAtAsc(5L)).thenReturn(List.of());
        when(currentUserProvider.getCurrentUser()).thenReturn(reporter);

        issueService.addComment(5L, new com.example.issue_tracker_backend.dto.CommentCreateRequest("Looks good"));

        verify(commentRepository, atLeastOnce()).save(any(IssueComment.class));
        verify(activityRepository, atLeastOnce()).save(activityCaptor.capture());
        boolean hasCommented = activityCaptor.getAllValues().stream()
                .anyMatch(activity -> activity.getType() == ActivityType.COMMENTED);
        assertThat(hasCommented).isTrue();
    }

    @Test
    void listIssues_usesPageableAndSort() {
        User owner = new User("owner@local", "hash", "Owner", UserRole.USER);
        Project project = new Project("Project", owner);
        Issue issue = new Issue(project, "Title", "Desc", IssueStatus.OPEN, IssuePriority.MEDIUM, null, owner);
        ReflectionTestUtils.setField(issue, "id", 1L);

        when(issueRepository.findAll(ArgumentMatchers.<Specification<Issue>>any(), any(Pageable.class))).thenAnswer(invocation -> {
            Pageable pageable = invocation.getArgument(1);
            return new PageImpl<>(List.of(issue), pageable, 51);
        });

        var response = issueService.listIssues(10L, IssueStatus.OPEN, IssuePriority.MEDIUM, null, null, null, "createdAt", "asc", 2, 25);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(issueRepository).findAll(ArgumentMatchers.<Specification<Issue>>any(), pageableCaptor.capture());
        Pageable pageable = pageableCaptor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(25);
        assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "createdAt"));
        assertThat(response.total()).isEqualTo(51);
    }
}
