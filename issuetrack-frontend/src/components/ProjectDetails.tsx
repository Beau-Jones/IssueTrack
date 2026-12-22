
import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import {
    deleteProject,
    getProject,
    type Project,
} from '../api/projects'
import { getProjectMembers } from '../api/projectMembers'
import IssueList from './IssueList'
import ProjectMembers from './ProjectMembers'
import DeleteConfirmationDialog from './DeleteConfirmationDialog'
import './ProjectDetails.css'

interface ProjectLoadResult {
    id: string
    project: Project | null
    error: string
}

interface ProjectDeleteControlProps {
    projectId: string
    projectName: string
}

function ProjectDeleteControl({
                                  projectId,
                                  projectName,
                              }: ProjectDeleteControlProps) {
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
                    throw new Error('Failed to verify current user')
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
                // Don't display destructive controls unless
                // the user's ownership has been verified.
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
            await deleteProject(projectId)

            navigate('/projects', {
                replace: true,
            })
        } catch (err) {
            setError(
                err instanceof Error
                    ? err.message
                    : 'Failed to delete project'
            )
        } finally {
            setDeleting(false)
        }
    }

    if (!isOwner) {
        return null
    }

    return (
        <section className="project-delete-section">
            <h2>Delete project</h2>

            <p className="project-delete-description">
                Permanently delete this project, including all
                its issues, discussions, and memberships.
                This action cannot be undone.
            </p>

            <button
                type="button"
                className="project-delete-button"
                onClick={openDialog}
                disabled={deleting}
            >
                Delete project
            </button>

            {showDialog && (
                <DeleteConfirmationDialog
                    title="Delete project"
                    description={
                        `Permanently delete "${projectName}" and all ` +
                        'its issues, discussions, and memberships? ' +
                        'This action cannot be undone.'
                    }
                    confirmLabel="Delete project"
                    requiredName={projectName}
                    busy={deleting}
                    error={error}
                    onClose={closeDialog}
                    onConfirm={handleDelete}
                />
            )}
        </section>
    )
}

export default function ProjectDetails() {
    const { id } = useParams()

    const [result, setResult] = useState<ProjectLoadResult | null>(
        null
    )

    useEffect(() => {
        if (!id) return

        let cancelled = false

        getProject(id)
            .then((project) => {
                if (!cancelled) {
                    setResult({
                        id,
                        project,
                        error: '',
                    })
                }
            })
            .catch((err) => {
                if (!cancelled) {
                    setResult({
                        id,
                        project: null,
                        error:
                            err instanceof Error
                                ? err.message
                                : 'Failed to load project',
                    })
                }
            })

        return () => {
            cancelled = true
        }
    }, [id])

    const currentResult = result?.id === id ? result : null

    return (
        <section className="project-details">
            {!id ? (
                <p role="alert">Invalid project URL.</p>
            ) : !currentResult ? (
                <p>Loading project...</p>
            ) : currentResult.error ? (
                <p role="alert">{currentResult.error}</p>
            ) : currentResult.project ? (
                <>
                    <header className="project-header">
                        <h1>{currentResult.project.name}</h1>

                        {currentResult.project.description && (
                            <p>
                                {currentResult.project.description}
                            </p>
                        )}
                    </header>

                    <IssueList
                        projectId={id}
                        refreshKey={0}
                    />

                    <ProjectMembers projectId={id} />

                    <ProjectDeleteControl
                        key={id}
                        projectId={id}
                        projectName={currentResult.project.name}
                    />
                </>
            ) : null}
        </section>
    )
}
