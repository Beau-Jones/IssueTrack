
import { useEffect, useState } from 'react'
import { NavLink } from 'react-router'
import { getProjects, type Project } from '../api/projects'

interface SidebarProjectsProps {
    refreshKey: number
}

interface ProjectsLoadResult {
    refreshKey: number
    projects: Project[]
    error: string
}

export default function SidebarProjects({
                                            refreshKey,
                                        }: SidebarProjectsProps) {
    const [result, setResult] = useState<ProjectsLoadResult | null>(null)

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
        <div className="sidebar-projects">
            <p className="sidebar-projects-heading">Your projects</p>

            {!currentResult ? (
                <p>Loading projects...</p>
            ) : currentResult.error ? (
                <p role="alert">{currentResult.error}</p>
            ) : currentResult.projects.length === 0 ? (
                <p>No projects yet.</p>
            ) : (
                <ul className="sidebar-project-list">
                    {currentResult.projects.map((project) => (
                        <li key={project.id}>
                            <NavLink
                                to={`/projects/${project.id}`}
                                className={({ isActive }) =>
                                    isActive
                                        ? 'sidebar-project-link sidebar-project-link--active'
                                        : 'sidebar-project-link'
                                }
                            >
                                {project.name}
                            </NavLink>
                        </li>
                    ))}
                </ul>
            )}
        </div>
    )
}
