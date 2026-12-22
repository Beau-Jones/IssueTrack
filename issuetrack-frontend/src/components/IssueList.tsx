
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import {
    getIssues,
    updateIssueStatus,
    type Issue,
} from '../api/issues'
import IssueBoard from './IssueBoard'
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

type IssueView = 'list' | 'board'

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
    const [view, setView] = useState<IssueView>('list')
    const [updatingIssueId, setUpdatingIssueId] = useState<number | null>(null)
    const [statusError, setStatusError] = useState('')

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
                        error:
                            err instanceof Error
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


    async function handleStatusChange(
        issueId: number,
        nextStatus: Issue['status']
    ) {
        const issue = currentResult?.issues.find(
            (item) => item.id === issueId
        )

        if (!issue || issue.status === nextStatus || updatingIssueId !== null) {
            return
        }

        setUpdatingIssueId(issueId)
        setStatusError('')

        // Immediately move the issue to its new column.
        setResult((current) => {
            if (
                current?.projectId !== projectId ||
                current?.refreshKey !== refreshKey
            ) {
                return current
            }

            return {
                ...current,
                issues: current.issues.map((item) =>
                    item.id === issueId
                        ? { ...item, status: nextStatus }
                        : item
                ),
            }
        })

        try {
            const updated = await updateIssueStatus(
                projectId,
                String(issueId),
                nextStatus
            )

            // Replace the optimistic issue with the saved response.
            setResult((current) => {
                if (
                    current?.projectId !== projectId ||
                    current?.refreshKey !== refreshKey
                ) {
                    return current
                }

                return {
                    ...current,
                    issues: current.issues.map((item) =>
                        item.id === updated.id ? updated : item
                    ),
                }
            })
        } catch (err) {
            // Restore the original issue if saving fails.
            setResult((current) => {
                if (
                    current?.projectId !== projectId ||
                    current?.refreshKey !== refreshKey
                ) {
                    return current
                }

                return {
                    ...current,
                    issues: current.issues.map((item) =>
                        item.id === issueId ? issue : item
                    ),
                }
            })

            setStatusError(
                err instanceof Error
                    ? err.message
                    : 'Failed to update issue status'
            )
        } finally {
            setUpdatingIssueId(null)
        }
    }

    return (
        <section className="issue-list">
            <div className="issue-list-header">
                <h3>Issues</h3>

                <div className="issue-list-actions">
                    <div
                        className="issue-view-toggle"
                        role="group"
                        aria-label="Issue view"
                    >
                        <button
                            type="button"
                            className={`issue-view-button ${
                                view === 'list'
                                    ? 'issue-view-button--active'
                                    : ''
                            }`}
                            aria-pressed={view === 'list'}
                            onClick={() => setView('list')}
                        >
                            List
                        </button>

                        <button
                            type="button"
                            className={`issue-view-button ${
                                view === 'board'
                                    ? 'issue-view-button--active'
                                    : ''
                            }`}
                            aria-pressed={view === 'board'}
                            onClick={() => setView('board')}
                        >
                            Board
                        </button>
                    </div>

                    <Link
                        to={`/projects/${projectId}/issues/new`}
                        className="new-issue-button"
                    >
                        + New Issue
                    </Link>
                </div>
            </div>

            {statusError && (
                <p role="alert">{statusError}</p>
            )}

            {!currentResult ? (
                <p>Loading issues...</p>
            ) : currentResult.error ? (
                <p role="alert">{currentResult.error}</p>
            ) : currentResult.issues.length === 0 ? (
                <p>No issues have been created yet.</p>
            ) : view === 'board' ? (
                <IssueBoard
                    projectId={projectId}
                    issues={currentResult.issues}
                    onStatusChange={handleStatusChange}
                    updatingIssueId={updatingIssueId}
                />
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
                                        <span
                                            className={`issue-status issue-status--${issue.status.toLowerCase()}`}
                                        >
                                            {statusLabels[issue.status]}
                                        </span>
                                </td>

                                <td>
                                    {priorityLabels[issue.priority]}
                                </td>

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
