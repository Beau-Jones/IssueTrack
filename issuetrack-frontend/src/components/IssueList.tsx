
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { getIssues, type Issue } from '../api/issues'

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
        result.refreshKey === refreshKey
            ? result
            : null

    return (
        <section>
            <h3>Issues</h3>

            {!currentResult ? (
                <p>Loading issues...</p>
            ) : currentResult.error ? (
                <p role="alert">{currentResult.error}</p>
            ) : currentResult.issues.length === 0 ? (
                <p>No issues have been created yet.</p>
            ) : (
                <ul>
                    {currentResult.issues.map((issue) => (
                        <li key={issue.id}>
                            <h4>
                                <Link to={`/projects/${projectId}/issues/${issue.id}`}>
                                    {issue.title}
                                </Link>
                            </h4>
                            <p>{issue.description}</p>
                            <p>Status: {issue.status}</p>
                            <p>Priority: {issue.priority}</p>
                            <p>Created by: {issue.createdBy}</p>
                        </li>
                    ))}
                </ul>
            )}
        </section>
    )
}
