
package com.issuetrack.backend.issue;

import com.issuetrack.backend.project.ProjectQueryService;
import com.issuetrack.backend.user.User;
import com.issuetrack.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class IssueMessageCreationService {

    private final IssueMessageRepository messageRepository;
    private final IssueRepository issueRepository;
    private final UserRepository userRepository;
    private final ProjectQueryService projectQueryService;

    public IssueMessageCreationService(
            IssueMessageRepository messageRepository,
            IssueRepository issueRepository,
            UserRepository userRepository,
            ProjectQueryService projectQueryService) {

        this.messageRepository = messageRepository;
        this.issueRepository = issueRepository;
        this.userRepository = userRepository;
        this.projectQueryService = projectQueryService;
    }

    @Transactional
    public IssueMessageResponse createMessage(
            Long projectId,
            Long issueId,
            String content,
            String email) {

        projectQueryService.getProjectForUser(projectId, email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        Issue issue = issueRepository
                .findByIdAndProject_Id(issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Issue not found"
                ));

        User author = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        if (content == null ||
                content.isBlank() ||
                content.length() > 2000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message must be between 1 and 2000 characters"
            );
        }

        IssueMessage message = new IssueMessage(
                issue,
                author,
                content.trim()
        );

        IssueMessage saved = messageRepository.save(message);

        return new IssueMessageResponse(
                saved.getId(),
                saved.getIssue().getId(),
                saved.getAuthor().getDisplayName(),
                saved.getContent(),
                saved.getCreatedAt()
        );
    }
}
