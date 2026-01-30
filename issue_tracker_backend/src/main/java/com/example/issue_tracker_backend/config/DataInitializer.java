package com.example.issue_tracker_backend.config;

import com.example.issue_tracker_backend.entity.*;
import com.example.issue_tracker_backend.repository.IssueActivityRepository;
import com.example.issue_tracker_backend.repository.IssueRepository;
import com.example.issue_tracker_backend.repository.ProjectRepository;
import com.example.issue_tracker_backend.repository.UserRepository;
import jakarta.transaction.Transactional;
import java.util.Set;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final IssueRepository issueRepository;
    private final IssueActivityRepository activityRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           ProjectRepository projectRepository,
                           IssueRepository issueRepository,
                           IssueActivityRepository activityRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.issueRepository = issueRepository;
        this.activityRepository = activityRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        User admin = new User("admin@issue.local", passwordEncoder.encode("password123"), "Admin", UserRole.ADMIN);
        User user = new User("user@issue.local", passwordEncoder.encode("password123"), "Demo User", UserRole.USER);
        userRepository.save(admin);
        userRepository.save(user);

        Project project = new Project("Core Platform", admin);
        projectRepository.save(project);

        Issue issue = new Issue(project, "Login fails on Safari", "Users report a blank screen after login on Safari 17.",
                IssueStatus.OPEN, IssuePriority.HIGH, user, admin);
        issue.setTags(Set.of("frontend", "bug"));
        issueRepository.save(issue);
        activityRepository.save(new IssueActivity(issue, admin, ActivityType.CREATED, "Issue created"));
    }
}
