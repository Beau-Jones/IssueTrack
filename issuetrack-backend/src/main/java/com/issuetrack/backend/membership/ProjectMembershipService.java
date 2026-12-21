
package com.issuetrack.backend.membership;

import com.issuetrack.backend.user.User;
import com.issuetrack.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProjectMembershipService {

    private final ProjectMembershipRepository membershipRepository;
    private final UserRepository userRepository;

    public ProjectMembershipService(
            ProjectMembershipRepository membershipRepository,
            UserRepository userRepository) {

        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void addMember(
            Long projectId,
            String memberEmail,
            String requestingUserEmail) {

        ProjectMembership requestingMembership = membershipRepository
                .findByProject_IdAndUser_Email(
                        projectId,
                        requestingUserEmail
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        if (requestingMembership.getRole() != MembershipRole.OWNER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only project owners can add members"
            );
        }

        User newMember = userRepository.findByEmail(memberEmail.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        if (membershipRepository.existsByProject_IdAndUser_Id(
                projectId,
                newMember.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "User is already a project member"
            );
        }

        ProjectMembership membership = new ProjectMembership(
                newMember,
                requestingMembership.getProject(),
                MembershipRole.MEMBER
        );

        membershipRepository.save(membership);
    }
}
