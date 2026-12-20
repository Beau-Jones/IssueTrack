
import { useState, type FormEvent } from 'react'
import { createIssue, type Issue } from '../api/issues'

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
        <section>
            <h3>Create an issue</h3>

            <form onSubmit={handleSubmit}>
                <div>
                    <label htmlFor="issueTitle">Issue title</label>
                    <input
                        id="issueTitle"
                        type="text"
                        value={title}
                        onChange={(event) => setTitle(event.target.value)}
                        maxLength={200}
                        required
                    />
                </div>

                <div>
                    <label htmlFor="issueDescription">Description</label>
                    <textarea
                        id="issueDescription"
                        value={description}
                        onChange={(event) => setDescription(event.target.value)}
                        maxLength={2000}
                    />
                </div>

                <button type="submit" disabled={loading}>
                    {loading ? 'Creating issue...' : 'Create issue'}
                </button>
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
