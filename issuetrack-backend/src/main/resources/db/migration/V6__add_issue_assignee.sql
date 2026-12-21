
ALTER TABLE issues
    ADD COLUMN assignee_id BIGINT
        REFERENCES users(id);

CREATE INDEX idx_issues_assignee_id
    ON issues(assignee_id);
