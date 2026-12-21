
import { useEffect, useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router'
import { getIssue, updateIssue, type Issue } from '../api/issues'
import IssueDiscussion from './IssueDiscussion'
import IssueAssignment from './IssueAssignment'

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
        <form onSubmit={handleSubmit}>
            <h2>Edit issue #{issue.id}</h2>

            <div>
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

            <div>
                <label htmlFor="issue-description">Description</label>
                <textarea
                    id="issue-description"
                    value={description}
                    onChange={(event) => setDescription(event.target.value)}
                    maxLength={2000}
                    rows={5}
                    disabled={saving}
                />
            </div>

            <div>
                <label htmlFor="issue-status">Status</label>
                <select
                    id="issue-status"
                    value={status}
                    onChange={(event) =>
                        setStatus(event.target.value as Issue['status'])
                    }
                    disabled={saving}
                >
                    <option value="TODO">To Do</option>
                    <option value="IN_PROGRESS">In Progress</option>
                    <option value="DONE">Done</option>
                </select>
            </div>

            <div>
                <label htmlFor="issue-priority">Priority</label>
                <select
                    id="issue-priority"
                    value={priority}
                    onChange={(event) =>
                        setPriority(event.target.value as Issue['priority'])
                    }
                    disabled={saving}
                >
                    <option value="LOW">Low</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="HIGH">High</option>
                </select>
            </div>

            {error && <p role="alert">{error}</p>}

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
        <>
            {isEditing ? (
                <IssueEditForm
                    projectId={projectId}
                    issue={issue}
                    onSaved={handleSaved}
                    onCancel={() => setIsEditing(false)}
                />
            ) : (
                <>
                    <h2>{issue.title}</h2>

                    <p>Issue ID: {issue.id}</p>

                    <p>{issue.description}</p>

                    <p>Status: {issue.status}</p>

                    <p>Priority: {issue.priority}</p>

                    <button
                        type="button"
                        onClick={() => {
                            setShowSuccess(false)
                            setIsEditing(true)
                        }}
                    >
                        Edit issue
                    </button>

                    {showSuccess && (
                        <p role="status">Changes saved successfully.</p>
                    )}
                </>
            )}

            <p>Created by: {issue.createdBy}</p>

            <p>
                Created: {new Date(issue.createdAt).toLocaleString()}
            </p>
        </>
    )
}

export default function IssueDetails() {
    const { projectId, issueId } = useParams()

    const [result, setResult] = useState<IssueLoadResult | null>(
        null
    )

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
        <section>
            <Link to={projectId ? `/projects/${projectId}` : '/projects'}>
                Back to project
            </Link>

            {!projectId || !issueId ? (
                <p role="alert">Invalid issue URL.</p>
            ) : !currentResult ? (
                <p>Loading issue...</p>
            ) : currentResult.error ? (
                <p role="alert">{currentResult.error}</p>
            ) : currentResult.issue ? (
                <>
                    <IssueContent
                        key={`${projectId}:${issueId}`}
                        projectId={projectId}
                        issue={currentResult.issue}
                        onIssueUpdated={(updated) => {
                            setResult((current) =>
                                current?.projectId === projectId &&
                                current?.issueId === issueId
                                    ? { ...current, issue: updated }
                                    : current
                            )
                        }}
                    />

                    <IssueAssignment
                        key={`${projectId}:${issueId}`}
                        projectId={projectId}
                        issue={currentResult.issue}
                        onAssigned={(updated) => {
                            setResult((current) =>
                                current?.projectId === projectId &&
                                current?.issueId === issueId
                                    ? { ...current, issue: updated }
                                    : current
                            )
                        }}
                    />

                    <IssueDiscussion
                        key={`${projectId}:${issueId}`}
                        projectId={projectId}
                        issueId={issueId}
                    />
                </>
            ) : null}
        </section>
    )
}
