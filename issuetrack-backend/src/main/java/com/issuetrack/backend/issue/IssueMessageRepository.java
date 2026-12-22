
package com.issuetrack.backend.issue;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IssueMessageRepository
        extends JpaRepository<IssueMessage, Long> {

    List<IssueMessage> findByIssue_IdOrderByCreatedAtAscIdAsc(
            Long issueId
    );

    @Modifying
    @Query("""
            DELETE FROM IssueMessage message
            WHERE message.issue.id = :issueId
            """)
    int deleteForIssue(@Param("issueId") Long issueId);

    @Modifying
    @Query("""
            DELETE FROM IssueMessage message
            WHERE message.issue.id IN (
                SELECT issue.id
                FROM Issue issue
                WHERE issue.project.id = :projectId
            )
            """)
    int deleteForProject(@Param("projectId") Long projectId);
}
