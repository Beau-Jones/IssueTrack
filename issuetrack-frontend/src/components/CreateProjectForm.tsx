
import { useState, type FormEvent } from 'react'
import { createProject, type Project } from '../api/projects'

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
                err instanceof Error ? err.message : 'Project creation failed'
            )
        } finally {
            setLoading(false)
        }
    }

    return (
        <section>
            <h2>Create a project</h2>

            <form onSubmit={handleSubmit}>
                <div>
                    <label htmlFor="projectName">Project name</label>
                    <input
                        id="projectName"
                        type="text"
                        value={name}
                        onChange={(event) => setName(event.target.value)}
                        maxLength={150}
                        required
                    />
                </div>

                <div>
                    <label htmlFor="projectDescription">Description</label>
                    <textarea
                        id="projectDescription"
                        value={description}
                        onChange={(event) => setDescription(event.target.value)}
                        maxLength={2000}
                    />
                </div>

                <button type="submit" disabled={loading}>
                    {loading ? 'Creating project...' : 'Create project'}
                </button>
            </form>

            {error && <p role="alert">{error}</p>}

            {createdProject && (
                <div role="status">
                    <h3>Project created successfully!</h3>
                    <p>Project ID: {createdProject.id}</p>
                    <p>Name: {createdProject.name}</p>
                    <p>Description: {createdProject.description}</p>
                </div>
            )}
        </section>
    )
}
