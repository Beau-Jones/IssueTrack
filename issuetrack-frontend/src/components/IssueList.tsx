
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { getIssues, type Issue } from '../api/issues'
import './IssueList.css'

interface IssueListProps {
    projectId: string
    refreshKey: number
}

interface IssueLoadResult {
    projectId: string
    refreshKey: number
    issues: Issue[]
    error: string
}

const statusLabels: Record<Issue['status'], string> = {
    TODO: 'To do',
    IN_PROGRESS: 'In progress',
    DONE: 'Done',
}

const priorityLabels: Record<Issue['priority'], string> = {
    LOW: 'Low',
    MEDIUM: 'Medium',
    HIGH: 'High',
}

export default function IssueList({
                                      projectId,
                                      refreshKey,
                                  }: IssueListProps) {
    const [result, setResult] = useState<IssueLoadResult | null>(null)

    useEffect(() => {
        let cancelled = false

        getIssues(projectId)
            .then((issues) => {
                if (!cancelled) {
                    setResult({
                        projectId,
                        refreshKey,
                        issues,
                        error: '',
                    })
                }
            })
            .catch((err) => {
                if (!cancelled) {
                    setResult({
                        projectId,
                        refreshKey,
                        issues: [],
                        error: err instanceof Error
                            ? err.message
                            : 'Failed to load issues',
                    })
                }
            })

        return () => {
            cancelled = true
        }
    }, [projectId, refreshKey])

    const currentResult =
        result?.projectId === projectId &&
        result?.refreshKey === refreshKey
            ? result
            : null

    return (
        <section className="issue-list">
            <div className="issue-list-header">
                <h3>Issues</h3>

                <Link
                    to={`/projects/${projectId}/issues/new`}
                    className="new-issue-button"
                >
                    + New Issue
                </Link>
            </div>

            {!currentResult ? (
                <p>Loading issues...</p>
            ) : currentResult.error ? (
                <p role="alert">{currentResult.error}</p>
            ) : currentResult.issues.length === 0 ? (
                <p>No issues have been created yet.</p>
            ) : (
                <div className="issue-table-container">
                    <table className="issue-table">
                        <thead>
                        <tr>
                            <th scope="col">Issue</th>
                            <th scope="col">Status</th>
                            <th scope="col">Priority</th>
                            <th scope="col">Assignee</th>
                        </tr>
                        </thead>

                        <tbody>
                        {currentResult.issues.map((issue) => (
                            <tr key={issue.id}>
                                <td>
                                    <Link
                                        to={`/projects/${projectId}/issues/${issue.id}`}
                                        className="issue-table-title"
                                    >
                                        {issue.title}
                                    </Link>
                                </td>

                                <td>
                    <span className={`issue-status issue-status--${issue.status.toLowerCase()}`}>
                      {statusLabels[issue.status]}
                    </span>
                                </td>

                                <td>{priorityLabels[issue.priority]}</td>

                                <td>
                                    {issue.assigneeName ?? 'Unassigned'}
                                </td>
                            </tr>
                        ))}
                        </tbody>
                    </table>
                </div>
            )}
        </section>
    )
}
