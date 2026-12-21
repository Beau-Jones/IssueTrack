
import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { getProject, type Project } from '../api/projects'
import IssueList from './IssueList'
import CreateIssueForm from './CreateIssueForm'
import ProjectMembers from './ProjectMembers'

interface ProjectLoadResult {
    id: string
    project: Project | null
    error: string
}

export default function ProjectDetails() {
    const { id } = useParams()

    const [result, setResult] = useState<ProjectLoadResult | null>(null)
    const [issueListRefreshKey, setIssueListRefreshKey] = useState(0)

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
        <section>
            <Link to="/projects">Back to projects</Link>

            {!id ? (
                <p role="alert">Invalid project URL.</p>
            ) : !currentResult ? (
                <p>Loading project...</p>
            ) : currentResult.error ? (
                <p role="alert">{currentResult.error}</p>
            ) : currentResult.project ? (
                <>
                    <h2>{currentResult.project.name}</h2>
                    <p>Project ID: {currentResult.project.id}</p>
                    <p>{currentResult.project.description}</p>

                    <IssueList
                        projectId={id}
                        refreshKey={issueListRefreshKey}
                    />

                    <CreateIssueForm
                        key={id}
                        projectId={id}
                        onIssueCreated={() =>
                            setIssueListRefreshKey((current) => current + 1)
                        }
                    />

                    <ProjectMembers projectId={id} />
                </>
            ) : null}
        </section>
    )
}
