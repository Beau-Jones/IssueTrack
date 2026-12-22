
package com.issuetrack.backend.membership;

import com.issuetrack.backend.project.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProjectMembershipRepository
        extends JpaRepository<ProjectMembership, Long> {

    @Query("""
        SELECT pm.project
        FROM ProjectMembership pm
        WHERE pm.user.email = :email
        ORDER BY pm.project.id DESC
        """)
    List<Project> findProjectsForUser(@Param("email") String email);

    @Query("""
        SELECT pm.project
        FROM ProjectMembership pm
        WHERE pm.project.id = :projectId
        AND pm.user.email = :email
        """)
    Optional<Project> findProjectForUser(
            @Param("projectId") Long projectId,
            @Param("email") String email
    );

    Optional<ProjectMembership> findByProject_IdAndUser_Email(
            Long projectId,
            String email
    );

    boolean existsByProject_IdAndUser_Id(
            Long projectId,
            Long userId
    );

    List<ProjectMembership> findByProject_IdOrderByIdAsc(
            Long projectId
    );

    @Modifying
    @Query("""
        DELETE FROM ProjectMembership pm
        WHERE pm.project.id = :projectId
        """)
    int deleteForProject(@Param("projectId") Long projectId);
}
