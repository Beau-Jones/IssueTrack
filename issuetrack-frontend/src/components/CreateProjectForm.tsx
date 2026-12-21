
import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { createProject, type Project } from '../api/projects'
import './CreateProjectForm.css'

interface CreateProjectFormProps {
    onProjectCreated: () => void
}

export default function CreateProjectForm({
                                              onProjectCreated,
                                          }: CreateProjectFormProps) {
    const [name, setName] = useState('')
    const [description, setDescription] = useState('')
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState('')
    const [createdProject, setCreatedProject] =
        useState<Project | null>(null)

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()

        if (loading || !name.trim()) return

        setLoading(true)
        setError('')
        setCreatedProject(null)

        try {
            const project = await createProject({
                name: name.trim(),
                description,
            })

            setCreatedProject(project)
            onProjectCreated()
            setName('')
            setDescription('')
        } catch (err) {
            setError(
                err instanceof Error
                    ? err.message
                    : 'Project creation failed'
            )
        } finally {
            setLoading(false)
        }
    }

    return (
        <section className="create-project">
            <h2>Create a project</h2>

            <form
                className="create-project-form"
                onSubmit={handleSubmit}
            >
                <div className="create-project-field">
                    <label htmlFor="projectName">Project name</label>
                    <input
                        id="projectName"
                        type="text"
                        value={name}
                        onChange={(event) => setName(event.target.value)}
                        placeholder="Enter a project name"
                        maxLength={150}
                        required
                        disabled={loading}
                    />
                </div>

                <div className="create-project-field">
                    <label htmlFor="projectDescription">
                        Description
                    </label>
                    <textarea
                        id="projectDescription"
                        value={description}
                        onChange={(event) =>
                            setDescription(event.target.value)
                        }
                        placeholder="What is this project about?"
                        maxLength={2000}
                        rows={3}
                        disabled={loading}
                    />
                </div>

                <div className="create-project-actions">
                    <button type="submit" disabled={loading}>
                        {loading ? 'Creating project...' : 'Create project'}
                    </button>
                </div>
            </form>

            {error && <p role="alert">{error}</p>}

            {createdProject && (
                <p role="status">
                    Project created successfully!{' '}
                    <Link to={`/projects/${createdProject.id}`}>
                        Open {createdProject.name}
                    </Link>
                </p>
            )}
        </section>
    )
}
