
package com.issuetrack.backend.issue;

import com.issuetrack.backend.project.ProjectQueryService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class IssueMessageQueryService {

    private final IssueMessageRepository messageRepository;
    private final IssueRepository issueRepository;
    private final ProjectQueryService projectQueryService;

    public IssueMessageQueryService(
            IssueMessageRepository messageRepository,
            IssueRepository issueRepository,
            ProjectQueryService projectQueryService) {

        this.messageRepository = messageRepository;
        this.issueRepository = issueRepository;
        this.projectQueryService = projectQueryService;
    }

    @Transactional(readOnly = true)
    public List<IssueMessageResponse> getMessages(
            Long projectId,
            Long issueId,
            String email) {

        projectQueryService.getProjectForUser(projectId, email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        issueRepository.findByIdAndProject_Id(issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Issue not found"
                ));

        return messageRepository
                .findByIssue_IdOrderByCreatedAtAscIdAsc(issueId)
                .stream()
                .map(message -> new IssueMessageResponse(
                        message.getId(),
                        message.getIssue().getId(),
                        message.getAuthor().getDisplayName(),
                        message.getContent(),
                        message.getCreatedAt()
                ))
                .toList();
    }
}
