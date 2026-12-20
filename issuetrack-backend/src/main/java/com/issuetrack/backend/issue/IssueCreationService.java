
package com.issuetrack.backend.issue;

import com.issuetrack.backend.project.Project;
import com.issuetrack.backend.project.ProjectQueryService;
import com.issuetrack.backend.user.User;
import com.issuetrack.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class IssueCreationService {

    private final IssueRepository issueRepository;
    private final ProjectQueryService projectQueryService;
    private final UserRepository userRepository;

    public IssueCreationService(
            IssueRepository issueRepository,
            ProjectQueryService projectQueryService,
            UserRepository userRepository) {

        this.issueRepository = issueRepository;
        this.projectQueryService = projectQueryService;
        this.userRepository = userRepository;
    }

    @Transactional
    public Issue createIssue(
            Long projectId,
            String title,
            String description,
            String email) {

        Project project = projectQueryService
                .getProjectForUser(projectId, email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        User creator = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated user not found"
                ));

        String normalizedTitle = title == null ? "" : title.trim();

        if (normalizedTitle.isEmpty() || normalizedTitle.length() > 200) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Issue title must be between 1 and 200 characters"
            );
        }

        Issue issue = new Issue(
                project,
                creator,
                normalizedTitle,
                description
        );

        return issueRepository.save(issue);
    }
}
