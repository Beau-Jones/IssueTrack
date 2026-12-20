import {useEffect, useState} from 'react'
import {Link} from 'react-router'
import {getProjects, type Project} from '../api/projects'

interface ProjectListProps {
    refreshKey: number
}

export default function ProjectList({
                                        refreshKey,
                                    }: ProjectListProps) {
    const [projects, setProjects] = useState<Project[]>([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')


    useEffect(() => {
        let cancelled = false

        getProjects()
            .then((data) => {
                if (!cancelled) {
                    setProjects(data)
                    setError('')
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
                            <Link to={`/projects/${project.id}`}>
                                {project.name}
                            </Link>
                        </li>
                    ))}
                </ul>
            )}
        </section>
    )
}
