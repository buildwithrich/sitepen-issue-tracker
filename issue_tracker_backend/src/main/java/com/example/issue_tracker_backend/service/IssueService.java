package com.example.issue_tracker_backend.service;

import com.example.issue_tracker_backend.dto.CommentCreateRequest;
import com.example.issue_tracker_backend.dto.IssueCreateRequest;
import com.example.issue_tracker_backend.dto.IssueDetailDto;
import com.example.issue_tracker_backend.dto.IssueDto;
import com.example.issue_tracker_backend.dto.IssueUpdateRequest;
import com.example.issue_tracker_backend.dto.PageResponse;
import com.example.issue_tracker_backend.entity.ActivityType;
import com.example.issue_tracker_backend.entity.Issue;
import com.example.issue_tracker_backend.entity.IssueActivity;
import com.example.issue_tracker_backend.entity.IssueComment;
import com.example.issue_tracker_backend.entity.IssuePriority;
import com.example.issue_tracker_backend.entity.IssueStatus;
import com.example.issue_tracker_backend.entity.Project;
import com.example.issue_tracker_backend.entity.User;
import com.example.issue_tracker_backend.entity.UserRole;
import com.example.issue_tracker_backend.repository.IssueActivityRepository;
import com.example.issue_tracker_backend.repository.IssueCommentRepository;
import com.example.issue_tracker_backend.repository.IssueRepository;
import com.example.issue_tracker_backend.repository.ProjectRepository;
import com.example.issue_tracker_backend.repository.UserRepository;
import com.example.issue_tracker_backend.websocket.IssueEventPublisher;
import jakarta.transaction.Transactional;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class IssueService {
    private final IssueRepository issueRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final IssueCommentRepository commentRepository;
    private final IssueActivityRepository activityRepository;
    private final CurrentUserProvider currentUserProvider;
    private final IssueEventPublisher eventPublisher;

    public IssueService(IssueRepository issueRepository,
                        ProjectRepository projectRepository,
                        UserRepository userRepository,
                        IssueCommentRepository commentRepository,
                        IssueActivityRepository activityRepository,
                        CurrentUserProvider currentUserProvider,
                        IssueEventPublisher eventPublisher) {
        this.issueRepository = issueRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.commentRepository = commentRepository;
        this.activityRepository = activityRepository;
        this.currentUserProvider = currentUserProvider;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public PageResponse<IssueDto> listIssues(Long projectId,
                                             IssueStatus status,
                                             IssuePriority priority,
                                             Long assigneeId,
                                             String tag,
                                             String text,
                                             String sortBy,
                                             String sortDir,
                                             int page,
                                             int size) {
        Specification<Issue> spec = Specification.where(IssueSpecifications.hasProjectId(projectId));
        if (status != null) {
            spec = spec.and(IssueSpecifications.hasStatus(status));
        }
        if (priority != null) {
            spec = spec.and(IssueSpecifications.hasPriority(priority));
        }
        if (assigneeId != null) {
            spec = spec.and(IssueSpecifications.hasAssigneeId(assigneeId));
        }
        if (tag != null && !tag.isBlank()) {
            spec = spec.and(IssueSpecifications.hasTag(tag));
        }
        if (text != null && !text.isBlank()) {
            spec = spec.and(IssueSpecifications.titleContains(text));
        }

        Sort sort = resolveSort(sortBy, sortDir);
        var pageable = PageRequest.of(page, size, sort);
        var result = issueRepository.findAll(spec, pageable);
        List<IssueDto> items = result.getContent().stream().map(DtoMapper::toIssueDto).toList();
        return new PageResponse<>(items, result.getTotalElements(), page, size);
    }

    @Transactional
    public IssueDetailDto getIssue(Long id) {
        Issue issue = issueRepository.findWithRelationsById(id)
                .orElseThrow(() -> new IllegalArgumentException("Issue not found"));
        List<IssueComment> comments = commentRepository.findByIssueIdOrderByCreatedAtAsc(id);
        List<IssueActivity> activities = activityRepository.findByIssueIdOrderByCreatedAtAsc(id);
        return DtoMapper.toIssueDetailDto(issue, comments, activities);
    }

    @Transactional
    public IssueDetailDto createIssue(Long projectId, IssueCreateRequest request) {
        User reporter = currentUserProvider.getCurrentUser();
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        User assignee = resolveAssignee(request.assigneeId());
        Issue issue = new Issue(project, request.title(), request.description(), request.status(), request.priority(), assignee, reporter);
        issue.setTags(normalizeTags(request.tags()));
        issueRepository.save(issue);

        IssueActivity activity = new IssueActivity(issue, reporter, ActivityType.CREATED, "Issue created");
        activityRepository.save(activity);

        IssueDetailDto detail = getIssue(issue.getId());
        eventPublisher.issueUpdated(projectId, DtoMapper.toIssueDto(issue));
        eventPublisher.issueDetailUpdated(issue.getId(), detail);
        return detail;
    }

    @Transactional
    public IssueDetailDto updateIssue(Long id, IssueUpdateRequest request) {
        Issue issue = issueRepository.findWithRelationsById(id)
                .orElseThrow(() -> new IllegalArgumentException("Issue not found"));
        User actor = currentUserProvider.getCurrentUser();
        assertIssueEditable(issue, actor);

        boolean statusChanged = issue.getStatus() != request.status();
        boolean assigneeChanged = !Objects.equals(getUserId(issue.getAssignee()), request.assigneeId());
        Set<String> newTags = normalizeTags(request.tags());
        boolean tagsChanged = !Objects.equals(issue.getTags(), newTags);

        issue.setTitle(request.title());
        issue.setDescription(request.description());
        issue.setPriority(request.priority());
        issue.setStatus(request.status());
        issue.setAssignee(resolveAssignee(request.assigneeId()));
        issue.setTags(newTags);

        if (statusChanged) {
            activityRepository.save(new IssueActivity(issue, actor, ActivityType.STATUS_CHANGED,
                    "Status changed to " + request.status()));
        }
        if (assigneeChanged) {
            activityRepository.save(new IssueActivity(issue, actor, ActivityType.ASSIGNEE_CHANGED,
                    "Assignee updated"));
        }
        if (tagsChanged) {
            activityRepository.save(new IssueActivity(issue, actor, ActivityType.TAGS_CHANGED,
                    "Tags updated"));
        }
        activityRepository.save(new IssueActivity(issue, actor, ActivityType.UPDATED, "Issue updated"));

        IssueDetailDto detail = getIssue(id);
        eventPublisher.issueUpdated(issue.getProject().getId(), DtoMapper.toIssueDto(issue));
        eventPublisher.issueDetailUpdated(issue.getId(), detail);
        return detail;
    }

    @Transactional
    public IssueDetailDto addComment(Long id, CommentCreateRequest request) {
        Issue issue = issueRepository.findWithRelationsById(id)
                .orElseThrow(() -> new IllegalArgumentException("Issue not found"));
        User actor = currentUserProvider.getCurrentUser();
        IssueComment comment = new IssueComment(issue, actor, request.body());
        commentRepository.save(comment);
        activityRepository.save(new IssueActivity(issue, actor, ActivityType.COMMENTED, "Comment added"));

        IssueDetailDto detail = getIssue(id);
        eventPublisher.issueUpdated(issue.getProject().getId(), DtoMapper.toIssueDto(issue));
        eventPublisher.issueDetailUpdated(issue.getId(), detail);
        return detail;
    }

    @Transactional
    public void deleteIssue(Long id) {
        Issue issue = issueRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Issue not found"));
        User actor = currentUserProvider.getCurrentUser();
        assertIssueEditable(issue, actor);
        issueRepository.delete(issue);
    }

    private User resolveAssignee(Long assigneeId) {
        if (assigneeId == null) {
            return null;
        }
        return userRepository.findById(assigneeId)
                .orElseThrow(() -> new IllegalArgumentException("Assignee not found"));
    }

    private void assertIssueEditable(Issue issue, User actor) {
        if (actor.getRole() == UserRole.ADMIN) {
            return;
        }
        if (issue.getProject().getOwner().getId().equals(actor.getId())) {
            return;
        }
        if (issue.getAssignee() != null && issue.getAssignee().getId().equals(actor.getId())) {
            return;
        }
        if (issue.getReporter().getId().equals(actor.getId())) {
            return;
        }
        throw new IllegalArgumentException("Not authorized to modify this issue");
    }

    private Long getUserId(User user) {
        return user == null ? null : user.getId();
    }

    private Set<String> normalizeTags(Set<String> tags) {
        if (tags == null) {
            return Set.of();
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String tag : tags) {
            if (tag == null) {
                continue;
            }
            String clean = tag.trim().toLowerCase();
            if (!clean.isBlank()) {
                normalized.add(clean);
            }
        }
        return normalized;
    }

    private Sort resolveSort(String sortBy, String sortDir) {
        String property = switch (sortBy == null ? "" : sortBy) {
            case "createdAt" -> "createdAt";
            case "priority" -> "priority";
            case "status" -> "status";
            case "title" -> "title";
            default -> "updatedAt";
        };
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, property);
    }
}
