
import { useEffect, useState, type FormEvent } from 'react'
import { assignIssue, type Issue } from '../api/issues'
import {
    getProjectMembers,
    type ProjectMember,
} from '../api/projectMembers'

interface IssueAssignmentProps {
    projectId: string
    issue: Issue
    onAssigned: (issue: Issue) => void
}

export default function IssueAssignment({
                                            projectId,
                                            issue,
                                            onAssigned,
                                        }: IssueAssignmentProps) {
    const [members, setMembers] = useState<ProjectMember[] | null>(
        null
    )
    const [loadError, setLoadError] = useState('')
    const [selectedAssigneeId, setSelectedAssigneeId] = useState(
        String(issue.assigneeId ?? '')
    )
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState('')
    const [success, setSuccess] = useState('')

    useEffect(() => {
        let cancelled = false

        getProjectMembers(projectId)
            .then((loadedMembers) => {
                if (!cancelled) {
                    setMembers(loadedMembers)
                }
            })
            .catch((err) => {
                if (!cancelled) {
                    setLoadError(
                        err instanceof Error
                            ? err.message
                            : 'Failed to load project members'
                    )
                }
            })

        return () => {
            cancelled = true
        }
    }, [projectId])

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()

        if (saving) return

        setSaving(true)
        setError('')
        setSuccess('')

        try {
            const assigneeId = selectedAssigneeId
                ? Number(selectedAssigneeId)
                : null

            const updated = await assignIssue(
                projectId,
                String(issue.id),
                assigneeId
            )

            onAssigned(updated)
            setSuccess('Assignment updated successfully.')
        } catch (err) {
            setError(
                err instanceof Error
                    ? err.message
                    : 'Failed to update assignment'
            )
        } finally {
            setSaving(false)
        }
    }

    return (
        <section>
            <h3>Assignment</h3>

            <p>
                Current assignee: {issue.assigneeName ?? 'Unassigned'}
            </p>

            {loadError && <p role="alert">{loadError}</p>}

            {!members && !loadError && (
                <p>Loading project members...</p>
            )}

            {members && (
                <form onSubmit={handleSubmit}>
                    <div>
                        <label htmlFor="issue-assignee">Assign to</label>

                        <select
                            id="issue-assignee"
                            value={selectedAssigneeId}
                            onChange={(event) => {
                                setSelectedAssigneeId(event.target.value)
                                setSuccess('')
                            }}
                            disabled={saving}
                        >
                            <option value="">Unassigned</option>

                            {members.map((member) => (
                                <option
                                    key={member.userId}
                                    value={member.userId}
                                >
                                    {member.displayName} ({member.email})
                                </option>
                            ))}
                        </select>
                    </div>

                    {error && <p role="alert">{error}</p>}
                    {success && <p role="status">{success}</p>}

                    <button
                        type="submit"
                        disabled={
                            saving ||
                            selectedAssigneeId === String(issue.assigneeId ?? '')
                        }
                    >
                        {saving ? 'Saving...' : 'Save assignment'}
                    </button>
                </form>
            )}
        </section>
    )
}
