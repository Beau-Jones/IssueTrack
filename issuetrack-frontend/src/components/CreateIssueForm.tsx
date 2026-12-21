
import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { createIssue, type Issue } from '../api/issues'
import './CreateIssueForm.css'

interface CreateIssueFormProps {
    projectId: string
    onIssueCreated: () => void
}

export default function CreateIssueForm({
                                            projectId,
                                            onIssueCreated,
                                        }: CreateIssueFormProps) {
    const [title, setTitle] = useState('')
    const [description, setDescription] = useState('')
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState('')
    const [createdIssue, setCreatedIssue] = useState<Issue | null>(null)

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()

        if (loading || !title.trim()) return

        setLoading(true)
        setError('')
        setCreatedIssue(null)

        try {
            const issue = await createIssue(projectId, {
                title: title.trim(),
                description,
            })

            setCreatedIssue(issue)
            onIssueCreated()
            setTitle('')
            setDescription('')
        } catch (err) {
            setError(
                err instanceof Error ? err.message : 'Issue creation failed'
            )
        } finally {
            setLoading(false)
        }
    }

    return (
        <section className="create-issue">
            <form className="create-issue-form" onSubmit={handleSubmit}>
                <div className="create-issue-field">
                    <label htmlFor="issueTitle">Issue title</label>
                    <input
                        id="issueTitle"
                        type="text"
                        value={title}
                        onChange={(event) => setTitle(event.target.value)}
                        placeholder="Enter an issue title"
                        maxLength={200}
                        required
                        disabled={loading}
                    />
                </div>

                <div className="create-issue-field">
                    <label htmlFor="issueDescription">Description</label>
                    <textarea
                        id="issueDescription"
                        value={description}
                        onChange={(event) => setDescription(event.target.value)}
                        placeholder="Describe the issue..."
                        maxLength={2000}
                        rows={5}
                        disabled={loading}
                    />
                </div>

                <div className="create-issue-actions">
                    <button type="submit" disabled={loading}>
                        {loading ? 'Creating issue...' : 'Create issue'}
                    </button>

                    <Link
                        to={`/projects/${projectId}`}
                        className="create-issue-cancel"
                        aria-disabled={loading}
                        onClick={(event) => {
                            if (loading) event.preventDefault()
                        }}
                    >
                        Cancel
                    </Link>
                </div>
            </form>

            {error && <p role="alert">{error}</p>}

            {createdIssue && (
                <p role="status">
                    Issue #{createdIssue.id} created successfully!
                </p>
            )}
        </section>
    )
}
