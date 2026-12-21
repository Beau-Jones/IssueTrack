
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { getProjects, type Project } from '../api/projects'
import './ProjectList.css'

interface ProjectListProps {
    refreshKey: number
}

interface ProjectLoadResult {
    refreshKey: number
    projects: Project[]
    error: string
}

export default function ProjectList({
                                        refreshKey,
                                    }: ProjectListProps) {
    const [result, setResult] = useState<ProjectLoadResult | null>(null)

    useEffect(() => {
        let cancelled = false

        getProjects()
            .then((projects) => {
                if (!cancelled) {
                    setResult({
                        refreshKey,
                        projects,
                        error: '',
                    })
                }
            })
            .catch((err) => {
                if (!cancelled) {
                    setResult({
                        refreshKey,
                        projects: [],
                        error: err instanceof Error
                            ? err.message
                            : 'Failed to load projects',
                    })
                }
            })

        return () => {
            cancelled = true
        }
    }, [refreshKey])

    const currentResult =
        result?.refreshKey === refreshKey ? result : null

    return (
        <section className="project-list">
            <header className="project-list-header">
                <h1>Your projects</h1>
                <p>Browse and manage your projects.</p>
            </header>

            {!currentResult ? (
                <p>Loading projects...</p>
            ) : currentResult.error ? (
                <p role="alert">{currentResult.error}</p>
            ) : currentResult.projects.length === 0 ? (
                <p>You don't have any projects yet.</p>
            ) : (
                <div className="project-card-grid">
                    {currentResult.projects.map((project) => (
                        <Link
                            key={project.id}
                            to={`/projects/${project.id}`}
                            className="project-card"
                        >
                            <h2>{project.name}</h2>

                            <p>
                                {project.description?.trim() ||
                                    'No description provided.'}
                            </p>
                        </Link>
                    ))}
                </div>
            )}
        </section>
    )
}
