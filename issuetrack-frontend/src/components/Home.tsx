
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { getProjects } from '../api/projects'
import './Home.css'

export default function Home() {
    const [projectCount, setProjectCount] = useState<number | null>(null)
    const [error, setError] = useState('')

    useEffect(() => {
        let cancelled = false

        getProjects()
            .then((projects) => {
                if (!cancelled) {
                    setProjectCount(projects.length)
                }
            })
            .catch((err) => {
                if (!cancelled) {
                    setError(
                        err instanceof Error
                            ? err.message
                            : 'Failed to load project summary'
                    )
                }
            })

        return () => {
            cancelled = true
        }
    }, [])

    return (
        <section className="home-page">
            <header className="home-header">
                <h1>Welcome to IssueTrack</h1>
                <p>
                    Your workspace for tracking issues and collaborating
                    with your team.
                </p>
            </header>

            <div className="home-overview">
                <section className="home-card">
                    <h2>Your projects</h2>

                    {error ? (
                        <p role="alert">{error}</p>
                    ) : projectCount === null ? (
                        <p>Loading projects...</p>
                    ) : (
                        <p className="home-stat">{projectCount}</p>
                    )}

                    <Link to="/projects">View projects</Link>
                </section>
            </div>
        </section>
    )
}
