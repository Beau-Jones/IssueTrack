
package com.issuetrack.backend.project;

import com.issuetrack.backend.membership.ProjectMembershipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectQueryService {

    private final ProjectMembershipRepository membershipRepository;

    public ProjectQueryService(
            ProjectMembershipRepository membershipRepository) {
        this.membershipRepository = membershipRepository;
    }

    @Transactional(readOnly = true)
    public List<Project> getProjectsForUser(String email) {
        return membershipRepository.findProjectsForUser(email);
    }
}
