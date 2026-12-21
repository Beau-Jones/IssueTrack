
import { useEffect, useState } from 'react'
import { useParams } from 'react-router'
import { getProject, type Project } from '../api/projects'
import IssueList from './IssueList'
import ProjectMembers from './ProjectMembers'
import './ProjectDetails.css'

interface ProjectLoadResult {
    id: string
    project: Project | null
    error: string
}

export default function ProjectDetails() {
    const { id } = useParams()

    const [result, setResult] = useState<ProjectLoadResult | null>(null)

    useEffect(() => {
        if (!id) return

        let cancelled = false

        getProject(id)
            .then((project) => {
                if (!cancelled) {
                    setResult({ id, project, error: '' })
                }
            })
            .catch((err) => {
                if (!cancelled) {
                    setResult({
                        id,
                        project: null,
                        error: err instanceof Error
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
                            <p>{currentResult.project.description}</p>
                        )}
                    </header>

                    <IssueList
                        projectId={id}
                        refreshKey={0}
                    />

                    <ProjectMembers projectId={id} />
                </>
            ) : null}
        </section>
    )
}
