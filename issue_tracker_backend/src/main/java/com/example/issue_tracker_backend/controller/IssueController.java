package com.example.issue_tracker_backend.controller;

import com.example.issue_tracker_backend.dto.CommentCreateRequest;
import com.example.issue_tracker_backend.dto.IssueCreateRequest;
import com.example.issue_tracker_backend.dto.IssueDetailDto;
import com.example.issue_tracker_backend.dto.IssueDto;
import com.example.issue_tracker_backend.dto.IssueUpdateRequest;
import com.example.issue_tracker_backend.dto.PageResponse;
import com.example.issue_tracker_backend.entity.IssuePriority;
import com.example.issue_tracker_backend.entity.IssueStatus;
import com.example.issue_tracker_backend.service.IssueService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class IssueController {
    private final IssueService issueService;

    public IssueController(IssueService issueService) {
        this.issueService = issueService;
    }

    @GetMapping("/projects/{projectId}/issues")
    public ResponseEntity<PageResponse<IssueDto>> listIssues(
            @PathVariable Long projectId,
            @RequestParam(required = false) IssueStatus status,
            @RequestParam(required = false) IssuePriority priority,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false, name = "q") String text,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(issueService.listIssues(projectId, status, priority, assigneeId, tag, text, sortBy, sortDir, page, size));
    }

    @PostMapping("/projects/{projectId}/issues")
    public ResponseEntity<IssueDetailDto> createIssue(@PathVariable Long projectId,
                                                      @Valid @RequestBody IssueCreateRequest request) {
        return ResponseEntity.ok(issueService.createIssue(projectId, request));
    }

    @GetMapping("/issues/{id}")
    public ResponseEntity<IssueDetailDto> getIssue(@PathVariable Long id) {
        return ResponseEntity.ok(issueService.getIssue(id));
    }

    @PutMapping("/issues/{id}")
    public ResponseEntity<IssueDetailDto> updateIssue(@PathVariable Long id,
                                                      @Valid @RequestBody IssueUpdateRequest request) {
        return ResponseEntity.ok(issueService.updateIssue(id, request));
    }

    @DeleteMapping("/issues/{id}")
    public ResponseEntity<Void> deleteIssue(@PathVariable Long id) {
        issueService.deleteIssue(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/issues/{id}/comments")
    public ResponseEntity<IssueDetailDto> addComment(@PathVariable Long id,
                                                     @Valid @RequestBody CommentCreateRequest request) {
        return ResponseEntity.ok(issueService.addComment(id, request));
    }
}
