
package com.issuetrack.backend.issue;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IssueRepository extends JpaRepository<Issue, Long> {

    List<Issue> findByProject_IdOrderByIdDesc(Long projectId);

    Optional<Issue> findByIdAndProject_Id(
            Long issueId,
            Long projectId
    );

    @Modifying
    @Query("""
            DELETE FROM Issue issue
            WHERE issue.project.id = :projectId
            """)
    int deleteForProject(@Param("projectId") Long projectId);
}
