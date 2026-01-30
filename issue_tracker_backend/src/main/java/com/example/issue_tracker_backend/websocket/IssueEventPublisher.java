package com.example.issue_tracker_backend.websocket;

import com.example.issue_tracker_backend.dto.IssueDetailDto;
import com.example.issue_tracker_backend.dto.IssueDto;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
public class IssueEventPublisher {
    private final SimpMessagingTemplate messagingTemplate;

    public IssueEventPublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void issueUpdated(Long projectId, IssueDto payload) {
        messagingTemplate.convertAndSend("/topic/projects/" + projectId + "/issues", payload);
    }

    public void issueDetailUpdated(Long issueId, IssueDetailDto payload) {
        messagingTemplate.convertAndSend("/topic/issues/" + issueId, payload);
    }
}
