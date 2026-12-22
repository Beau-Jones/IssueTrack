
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
type StatusFilter = 'ALL' | Issue['status']
type PriorityFilter = 'ALL' | Issue['priority']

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
    const [updatingIssueId, setUpdatingIssueId] =
        useState<number | null>(null)
    const [statusError, setStatusError] = useState('')

    // Shared filters for List and Board views.
    const [searchText, setSearchText] = useState('')
    const [statusFilter, setStatusFilter] =
        useState<StatusFilter>('ALL')
    const [priorityFilter, setPriorityFilter] =
        useState<PriorityFilter>('ALL')
    const [assigneeFilter, setAssigneeFilter] = useState('ALL')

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

    const allIssues = currentResult?.issues ?? []

    const normalizedSearch = searchText.trim().toLowerCase()

    const filtersActive =
        normalizedSearch !== '' ||
        statusFilter !== 'ALL' ||
        priorityFilter !== 'ALL' ||
        assigneeFilter !== 'ALL'

    const filteredIssues = allIssues.filter((issue) => {
        const matchesSearch =
            issue.title.toLowerCase().includes(normalizedSearch)

        const matchesStatus =
            statusFilter === 'ALL' ||
            issue.status === statusFilter

        const matchesPriority =
            priorityFilter === 'ALL' ||
            issue.priority === priorityFilter

        const matchesAssignee =
            assigneeFilter === 'ALL' ||
            (assigneeFilter === 'UNASSIGNED'
                ? issue.assigneeId === null
                : String(issue.assigneeId) === assigneeFilter)

        return (
            matchesSearch &&
            matchesStatus &&
            matchesPriority &&
            matchesAssignee
        )
    })

    // Derive assignee options from the project's loaded issues.
    // Use user IDs rather than names to distinguish users reliably.
    const assigneeOptions = Array.from(
        new Map(
            allIssues
                .filter((issue) => issue.assigneeId !== null)
                .map((issue) => [
                    String(issue.assigneeId),
                    issue.assigneeName ?? `User #${issue.assigneeId}`,
                ] as const)
        ).entries()
    ).sort((a, b) => a[1].localeCompare(b[1]))

    function clearFilters() {
        setSearchText('')
        setStatusFilter('ALL')
        setPriorityFilter('ALL')
        setAssigneeFilter('ALL')
    }

    async function handleStatusChange(
        issueId: number,
        nextStatus: Issue['status']
    ) {
        const issue = currentResult?.issues.find(
            (item) => item.id === issueId
        )

        if (
            !issue ||
            issue.status === nextStatus ||
            updatingIssueId !== null
        ) {
            return
        }

        setUpdatingIssueId(issueId)
        setStatusError('')

        // Move the issue immediately while the API request runs.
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

            // Use the backend response as the final saved state.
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
            // Restore the issue if the update fails.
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

            {currentResult &&
                !currentResult.error &&
                allIssues.length > 0 && (
                    <div className="issue-filters">
                        <div className="issue-filter-field issue-filter-search">
                            <label htmlFor="issue-search">
                                Search issues
                            </label>
                            <input
                                id="issue-search"
                                type="search"
                                value={searchText}
                                onChange={(event) =>
                                    setSearchText(event.target.value)
                                }
                                placeholder="Search by title..."
                            />
                        </div>

                        <div className="issue-filter-field">
                            <label htmlFor="issue-status-filter">
                                Status
                            </label>
                            <select
                                id="issue-status-filter"
                                value={statusFilter}
                                onChange={(event) =>
                                    setStatusFilter(
                                        event.target.value as StatusFilter
                                    )
                                }
                            >
                                <option value="ALL">All statuses</option>
                                <option value="TODO">To do</option>
                                <option value="IN_PROGRESS">
                                    In progress
                                </option>
                                <option value="DONE">Done</option>
                            </select>
                        </div>

                        <div className="issue-filter-field">
                            <label htmlFor="issue-priority-filter">
                                Priority
                            </label>
                            <select
                                id="issue-priority-filter"
                                value={priorityFilter}
                                onChange={(event) =>
                                    setPriorityFilter(
                                        event.target.value as PriorityFilter
                                    )
                                }
                            >
                                <option value="ALL">All priorities</option>
                                <option value="HIGH">High</option>
                                <option value="MEDIUM">Medium</option>
                                <option value="LOW">Low</option>
                            </select>
                        </div>

                        <div className="issue-filter-field">
                            <label htmlFor="issue-assignee-filter">
                                Assignee
                            </label>
                            <select
                                id="issue-assignee-filter"
                                value={assigneeFilter}
                                onChange={(event) =>
                                    setAssigneeFilter(event.target.value)
                                }
                            >
                                <option value="ALL">All assignees</option>
                                <option value="UNASSIGNED">
                                    Unassigned
                                </option>

                                {assigneeOptions.map(([id, name]) => (
                                    <option key={id} value={id}>
                                        {name}
                                    </option>
                                ))}
                            </select>
                        </div>

                        <div className="issue-filter-summary">
                            <span aria-live="polite">
                                Showing {filteredIssues.length} of{' '}
                                {allIssues.length} issues
                            </span>

                            {filtersActive && (
                                <button
                                    type="button"
                                    className="issue-clear-filters"
                                    onClick={clearFilters}
                                >
                                    Clear filters
                                </button>
                            )}
                        </div>
                    </div>
                )}

            {!currentResult ? (
                <p>Loading issues...</p>
            ) : currentResult.error ? (
                <p role="alert">{currentResult.error}</p>
            ) : allIssues.length === 0 ? (
                <p>No issues have been created yet.</p>
            ) : filteredIssues.length === 0 ? (
                <p>No issues match your filters.</p>
            ) : view === 'board' ? (
                <IssueBoard
                    projectId={projectId}
                    issues={filteredIssues}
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
                        {filteredIssues.map((issue) => (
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
