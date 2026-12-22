
import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import {
    deleteIssue,
    getIssue,
    updateIssue,
    type Issue,
} from '../api/issues'
import { getProjectMembers } from '../api/projectMembers'
import IssueDiscussion from './IssueDiscussion'
import IssueAssignment from './IssueAssignment'
import DeleteConfirmationDialog from './DeleteConfirmationDialog'
import './IssueDetails.css'

interface IssueLoadResult {
    projectId: string
    issueId: string
    issue: Issue | null
    error: string
}

interface IssueEditFormProps {
    projectId: string
    issue: Issue
    onSaved: (issue: Issue) => void
    onCancel: () => void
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

function IssueEditForm({
                           projectId,
                           issue,
                           onSaved,
                           onCancel,
                       }: IssueEditFormProps) {
    const [title, setTitle] = useState(issue.title)
    const [description, setDescription] = useState(
        issue.description ?? ''
    )
    const [status, setStatus] = useState<Issue['status']>(
        issue.status
    )
    const [priority, setPriority] = useState<Issue['priority']>(
        issue.priority
    )
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState('')

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()

        if (!title.trim()) {
            setError('Issue title cannot be blank')
            return
        }

        setSaving(true)
        setError('')

        try {
            const updated = await updateIssue(
                projectId,
                String(issue.id),
                {
                    title,
                    description: description || null,
                    status,
                    priority,
                }
            )

            onSaved(updated)
        } catch (err) {
            setError(
                err instanceof Error
                    ? err.message
                    : 'Failed to update issue'
            )
        } finally {
            setSaving(false)
        }
    }

    return (
        <form className="issue-edit-form" onSubmit={handleSubmit}>
            <h2>Edit issue</h2>

            <div className="issue-edit-field">
                <label htmlFor="issue-title">Title</label>
                <input
                    id="issue-title"
                    type="text"
                    value={title}
                    onChange={(event) => setTitle(event.target.value)}
                    maxLength={200}
                    required
                    disabled={saving}
                />
            </div>

            <div className="issue-edit-field">
                <label htmlFor="issue-description">Description</label>
                <textarea
                    id="issue-description"
                    value={description}
                    onChange={(event) =>
                        setDescription(event.target.value)
                    }
                    maxLength={2000}
                    rows={5}
                    disabled={saving}
                />
            </div>

            <div className="issue-edit-field">
                <label htmlFor="issue-status">Status</label>
                <select
                    id="issue-status"
                    value={status}
                    onChange={(event) =>
                        setStatus(
                            event.target.value as Issue['status']
                        )
                    }
                    disabled={saving}
                >
                    <option value="TODO">To Do</option>
                    <option value="IN_PROGRESS">In Progress</option>
                    <option value="DONE">Done</option>
                </select>
            </div>

            <div className="issue-edit-field">
                <label htmlFor="issue-priority">Priority</label>
                <select
                    id="issue-priority"
                    value={priority}
                    onChange={(event) =>
                        setPriority(
                            event.target.value as Issue['priority']
                        )
                    }
                    disabled={saving}
                >
                    <option value="LOW">Low</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="HIGH">High</option>
                </select>
            </div>

            {error && <p role="alert">{error}</p>}

            <div className="issue-edit-actions">
                <button type="submit" disabled={saving}>
                    {saving ? 'Saving...' : 'Save changes'}
                </button>

                <button
                    type="button"
                    onClick={onCancel}
                    disabled={saving}
                >
                    Cancel
                </button>
            </div>
        </form>
    )
}

interface IssueContentProps {
    projectId: string
    issue: Issue
    onIssueUpdated: (issue: Issue) => void
}

function IssueContent({
                          projectId,
                          issue,
                          onIssueUpdated,
                      }: IssueContentProps) {
    const [isEditing, setIsEditing] = useState(false)
    const [showSuccess, setShowSuccess] = useState(false)

    function handleSaved(updated: Issue) {
        onIssueUpdated(updated)
        setIsEditing(false)
        setShowSuccess(true)
    }

    return (
        <section className="issue-content">
            {isEditing ? (
                <IssueEditForm
                    projectId={projectId}
                    issue={issue}
                    onSaved={handleSaved}
                    onCancel={() => setIsEditing(false)}
                />
            ) : (
                <>
                    <div className="issue-section-heading">
                        <h2>Description</h2>

                        <button
                            type="button"
                            onClick={() => {
                                setShowSuccess(false)
                                setIsEditing(true)
                            }}
                        >
                            Edit issue
                        </button>
                    </div>

                    <p className="issue-description">
                        {issue.description ||
                            'No description provided.'}
                    </p>

                    {showSuccess && (
                        <p role="status">
                            Changes saved successfully.
                        </p>
                    )}
                </>
            )}
        </section>
    )
}

interface IssueDeleteControlProps {
    projectId: string
    issueId: string
    issueTitle: string
}

function IssueDeleteControl({
                                projectId,
                                issueId,
                                issueTitle,
                            }: IssueDeleteControlProps) {
    const navigate = useNavigate()

    const [isOwner, setIsOwner] = useState(false)
    const [showDialog, setShowDialog] = useState(false)
    const [deleting, setDeleting] = useState(false)
    const [error, setError] = useState('')

    useEffect(() => {
        let cancelled = false

        async function checkOwnership() {
            try {
                const [members, userResponse] = await Promise.all([
                    getProjectMembers(projectId),
                    fetch('/api/auth/me', {
                        credentials: 'same-origin',
                    }),
                ])

                if (!userResponse.ok) {
                    throw new Error(
                        'Failed to verify current user'
                    )
                }

                const currentUser = (
                    await userResponse.json()
                ) as { email: string }

                const owner = members.some(
                    (member) =>
                        member.role === 'OWNER' &&
                        member.email.toLowerCase() ===
                        currentUser.email.toLowerCase()
                )

                if (!cancelled) {
                    setIsOwner(owner)
                }
            } catch {
                if (!cancelled) {
                    setIsOwner(false)
                }
            }
        }

        void checkOwnership()

        return () => {
            cancelled = true
        }
    }, [projectId])

    function openDialog() {
        setError('')
        setShowDialog(true)
    }

    function closeDialog() {
        if (deleting) {
            return
        }

        setShowDialog(false)
        setError('')
    }

    async function handleDelete() {
        if (!isOwner || deleting) {
            return
        }

        setDeleting(true)
        setError('')

        try {
            await deleteIssue(projectId, issueId)

            navigate(`/projects/${projectId}`, {
                replace: true,
            })
        } catch (err) {
            setError(
                err instanceof Error
                    ? err.message
                    : 'Failed to delete issue'
            )
        } finally {
            setDeleting(false)
        }
    }

    if (!isOwner) {
        return null
    }

    return (
        <div className="issue-delete-section">
            <button
                type="button"
                className="issue-delete-button"
                onClick={openDialog}
                disabled={deleting}
            >
                Delete issue
            </button>

            {showDialog && (
                <DeleteConfirmationDialog
                    title="Delete issue"
                    description={
                        `Permanently delete "${issueTitle}" and all ` +
                        'its discussion messages? This action cannot ' +
                        'be undone.'
                    }
                    confirmLabel="Delete issue"
                    busy={deleting}
                    error={error}
                    onClose={closeDialog}
                    onConfirm={handleDelete}
                />
            )}
        </div>
    )
}

interface IssueWorkspaceProps {
    projectId: string
    issueId: string
    issue: Issue
    onIssueUpdated: (issue: Issue) => void
}

function IssueWorkspace({
                            projectId,
                            issueId,
                            issue,
                            onIssueUpdated,
                        }: IssueWorkspaceProps) {
    return (
        <section className="issue-details">
            <header className="issue-page-header">
                <Link
                    to={`/projects/${projectId}`}
                    className="issue-back-link"
                >
                    Back to project
                </Link>

                <p className="issue-reference">
                    Issue #{issue.id}
                </p>

                <h1>{issue.title}</h1>
            </header>

            <div className="issue-workspace">
                <main className="issue-main">
                    <IssueContent
                        projectId={projectId}
                        issue={issue}
                        onIssueUpdated={onIssueUpdated}
                    />

                    <div className="issue-discussion-section">
                        <IssueDiscussion
                            projectId={projectId}
                            issueId={issueId}
                        />
                    </div>
                </main>

                <aside className="issue-properties">
                    <h2>Properties</h2>

                    <div className="issue-property">
                        <span className="issue-property-label">
                            Status
                        </span>
                        <span
                            className={`issue-status issue-status--${issue.status.toLowerCase()}`}
                        >
                            {statusLabels[issue.status]}
                        </span>
                    </div>

                    <div className="issue-property">
                        <span className="issue-property-label">
                            Priority
                        </span>
                        <span>
                            {priorityLabels[issue.priority]}
                        </span>
                    </div>

                    <IssueAssignment
                        projectId={projectId}
                        issue={issue}
                        onAssigned={onIssueUpdated}
                    />

                    <div className="issue-property">
                        <span className="issue-property-label">
                            Created by
                        </span>
                        <span>{issue.createdBy}</span>
                    </div>

                    <div className="issue-property">
                        <span className="issue-property-label">
                            Created
                        </span>
                        <span>
                            {new Date(
                                issue.createdAt
                            ).toLocaleString()}
                        </span>
                    </div>

                    <IssueDeleteControl
                        projectId={projectId}
                        issueId={issueId}
                        issueTitle={issue.title}
                    />
                </aside>
            </div>
        </section>
    )
}

export default function IssueDetails() {
    const { projectId, issueId } = useParams()

    const [result, setResult] =
        useState<IssueLoadResult | null>(null)

    useEffect(() => {
        if (!projectId || !issueId) return

        let cancelled = false

        getIssue(projectId, issueId)
            .then((issue) => {
                if (!cancelled) {
                    setResult({
                        projectId,
                        issueId,
                        issue,
                        error: '',
                    })
                }
            })
            .catch((err) => {
                if (!cancelled) {
                    setResult({
                        projectId,
                        issueId,
                        issue: null,
                        error:
                            err instanceof Error
                                ? err.message
                                : 'Failed to load issue',
                    })
                }
            })

        return () => {
            cancelled = true
        }
    }, [projectId, issueId])

    const currentResult =
        result?.projectId === projectId &&
        result?.issueId === issueId
            ? result
            : null

    return (
        <>
            {!projectId || !issueId ? (
                <p role="alert">Invalid issue URL.</p>
            ) : !currentResult ? (
                <p>Loading issue...</p>
            ) : currentResult.error ? (
                <p role="alert">
                    {currentResult.error}
                </p>
            ) : currentResult.issue ? (
                <IssueWorkspace
                    key={`${projectId}:${issueId}`}
                    projectId={projectId}
                    issueId={issueId}
                    issue={currentResult.issue}
                    onIssueUpdated={(updated) => {
                        setResult((current) =>
                            current?.projectId === projectId &&
                            current?.issueId === issueId
                                ? {
                                    ...current,
                                    issue: updated,
                                }
                                : current
                        )
                    }}
                />
            ) : null}
        </>
    )
}
