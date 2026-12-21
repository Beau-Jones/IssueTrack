package com.issuetrack.backend.membership;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProjectMembershipQueryService {

    private final ProjectMembershipRepository membershipRepository;

    public ProjectMembershipQueryService(
            ProjectMembershipRepository membershipRepository) {

        this.membershipRepository = membershipRepository;
    }

    @Transactional(readOnly = true)
    public List<ProjectMemberResponse> getMembers(
            Long projectId,
            String requestingUserEmail) {

        membershipRepository
                .findByProject_IdAndUser_Email(
                        projectId,
                        requestingUserEmail
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        return membershipRepository
                .findByProject_IdOrderByIdAsc(projectId)
                .stream()
                .map(membership -> new ProjectMemberResponse(
                        membership.getUser().getId(),
                        membership.getUser().getDisplayName(),
                        membership.getUser().getEmail(),
                        membership.getRole(),
                        membership.getJoinedAt()
                ))
                .toList();
    }
}
