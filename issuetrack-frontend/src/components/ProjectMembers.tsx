import {useEffect, useState, type FormEvent} from 'react'
import {
    addProjectMember,
    getProjectMembers,
    type ProjectMember,
} from '../api/projectMembers'
import './ProjectMembers.css'

interface ProjectMembersProps {
    projectId: string
}

interface MembersLoadResult {
    projectId: string
    members: ProjectMember[]
    currentUserEmail: string
    error: string
}

export default function ProjectMembers({
                                           projectId,
                                       }: ProjectMembersProps) {
    const [result, setResult] = useState<MembersLoadResult | null>(null)
    const [email, setEmail] = useState('')
    const [adding, setAdding] = useState(false)
    const [addError, setAddError] = useState('')
    const [success, setSuccess] = useState('')

    useEffect(() => {
        let cancelled = false

        async function loadMembers() {
            try {
                const [members, response] = await Promise.all([
                    getProjectMembers(projectId),
                    fetch('/api/auth/me'),
                ])

                if (!response.ok) {
                    throw new Error('Failed to identify current user')
                }

                const currentUser = await response.json() as {
                    email: string
                }

                if (!cancelled) {
                    setResult({
                        projectId,
                        members,
                        currentUserEmail: currentUser.email,
                        error: '',
                    })
                }
            } catch (err) {
                if (!cancelled) {
                    setResult({
                        projectId,
                        members: [],
                        currentUserEmail: '',
                        error: err instanceof Error
                            ? err.message
                            : 'Failed to load project members',
                    })
                }
            }
        }

        void loadMembers()

        return () => {
            cancelled = true
        }
    }, [projectId])

    const currentResult =
        result?.projectId === projectId ? result : null

    const isOwner = currentResult?.members.some(
        (member) =>
            member.email.toLowerCase() ===
            currentResult.currentUserEmail.toLowerCase() &&
            member.role === 'OWNER'
    ) ?? false

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()

        if (adding || !email.trim()) {
            return
        }

        setAdding(true)
        setAddError('')
        setSuccess('')

        try {
            await addProjectMember(projectId, email.trim())

            const updatedMembers = await getProjectMembers(projectId)

            setResult((current) =>
                current?.projectId === projectId
                    ? {...current, members: updatedMembers}
                    : current
            )

            setEmail('')
            setSuccess('Member added successfully.')
        } catch (err) {
            setAddError(
                err instanceof Error
                    ? err.message
                    : 'Failed to add project member'
            )
        } finally {
            setAdding(false)
        }
    }

    return (
        <section className="project-members">
            <h3>Project Members</h3>

            {!currentResult ? (
                <p>Loading members...</p>
            ) : currentResult.error ? (
                <p role="alert">{currentResult.error}</p>
            ) : (
                <>
                    <div className="project-members-table-container">
                        <table className="project-members-table">
                            <thead>
                            <tr>
                                <th scope="col">Member</th>
                                <th scope="col">Email</th>
                                <th scope="col">Role</th>
                            </tr>
                            </thead>
                            <tbody>
                            {currentResult.members.map((member) => (
                                <tr key={member.userId}>
                                    <td>
                                        <strong>{member.displayName}</strong>
                                    </td>
                                    <td>{member.email}</td>
                                    <td>
                                        <span className="member-role">
                                            {member.role === 'OWNER' ? 'Owner' : 'Member'}
                                        </span>
                                    </td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>

                    {isOwner && (
                        <form onSubmit={handleSubmit}>
                            <h4>Add project member</h4>

                            <div>
                                <label htmlFor="member-email">
                                    User email
                                </label>

                                <input
                                    id="member-email"
                                    type="email"
                                    value={email}
                                    onChange={(event) =>
                                        setEmail(event.target.value)
                                    }
                                    placeholder="user@example.com"
                                    required
                                    disabled={adding}
                                />
                            </div>

                            {addError && <p role="alert">{addError}</p>}

                            {success && <p role="status">{success}</p>}

                            <button type="submit" disabled={adding}>
                                {adding ? 'Adding...' : 'Add member'}
                            </button>
                        </form>
                    )}
                </>
            )}
        </section>
    )
}
