
package com.issuetrack.backend.membership;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectMembershipRepository
        extends JpaRepository<ProjectMembership, Long> {
}
