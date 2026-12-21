
package com.issuetrack.backend.issue;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IssueMessageRepository
        extends JpaRepository<IssueMessage, Long> {

    List<IssueMessage> findByIssue_IdOrderByCreatedAtAscIdAsc(
            Long issueId
    );
}
