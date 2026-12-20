
package com.issuetrack.backend.issue;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IssueRepository extends JpaRepository<Issue, Long> {

    List<Issue> findByProject_IdOrderByIdDesc(Long projectId);

    Optional<Issue> findByIdAndProject_Id(
            Long issueId,
            Long projectId
    );
}
