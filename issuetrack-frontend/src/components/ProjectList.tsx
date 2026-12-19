
import { useEffect, useState } from 'react'
import { getProjects, type Project } from '../api/projects'

interface ProjectListProps {
    refreshKey: number
}

export default function ProjectList({
                                        refreshKey,
                                    }: ProjectListProps) {
    const [projects, setProjects] = useState<Project[]>([])
    const [selectedProject, setSelectedProject] =
        useState<Project | null>(null)
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')

    useEffect(() => {
        let cancelled = false

        getProjects()
            .then((data) => {
                if (!cancelled) {
                    setProjects(data)
                }
            })
            .catch((err) => {
                if (!cancelled) {
                    setError(
                        err instanceof Error
                            ? err.message
                            : 'Failed to load projects'
                    )
                }
            })
            .finally(() => {
                if (!cancelled) {
                    setLoading(false)
                }
            })

        return () => {
            cancelled = true
        }
    }, [refreshKey])

    if (selectedProject) {
        return (
            <section>
                <button
                    type="button"
                    onClick={() => setSelectedProject(null)}
                >
                    Back to projects
                </button>

                <h2>{selectedProject.name}</h2>
                <p>Project ID: {selectedProject.id}</p>
                <p>{selectedProject.description}</p>
            </section>
        )
    }

    return (
        <section>
            <h2>Your projects</h2>

            {loading && <p>Loading projects...</p>}

            {error && <p role="alert">{error}</p>}

            {!loading && !error && projects.length === 0 && (
                <p>You don't have any projects yet.</p>
            )}

            {!loading && !error && (
                <ul>
                    {projects.map((project) => (
                        <li key={project.id}>
                            <button
                                type="button"
                                onClick={() => setSelectedProject(project)}
                            >
                                {project.name}
                            </button>
                        </li>
                    ))}
                </ul>
            )}
        </section>
    )
}
