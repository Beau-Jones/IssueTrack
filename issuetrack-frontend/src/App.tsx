
import { useEffect, useState } from 'react'
import { Routes, Route, Navigate } from 'react-router'
import { getCurrentUser, logout } from './api/auth'
import AppShell from './components/AppShell'
import RegisterForm from './components/RegisterForm'
import LoginForm from './components/LoginForm'
import CreateProjectForm from './components/CreateProjectForm'
import ProjectList from './components/ProjectList'
import ProjectDetails from './components/ProjectDetails'
import IssueDetails from './components/IssueDetails'
import CreateIssuePage from './components/CreateIssuePage'
import Home from './components/Home'

function App() {
    const [currentUserEmail, setCurrentUserEmail] =
        useState<string | null>(null)

    const [checkingSession, setCheckingSession] = useState(true)
    const [loggingOut, setLoggingOut] = useState(false)
    const [error, setError] = useState('')
    const [projectListRefreshKey, setProjectListRefreshKey] = useState(0)

    useEffect(() => {
        let cancelled = false

        getCurrentUser()
            .then((user) => {
                if (!cancelled) {
                    setCurrentUserEmail(user.email)
                }
            })
            .catch(() => {
                if (!cancelled) {
                    setCurrentUserEmail(null)
                }
            })
            .finally(() => {
                if (!cancelled) {
                    setCheckingSession(false)
                }
            })

        return () => {
            cancelled = true
        }
    }, [])

    async function handleLogout() {
        setLoggingOut(true)
        setError('')

        try {
            await logout()
            setCurrentUserEmail(null)
        } catch (err) {
            setError(
                err instanceof Error ? err.message : 'Logout failed'
            )
        } finally {
            setLoggingOut(false)
        }
    }

    if (checkingSession) {
        return (
            <main>
                <h1>IssueTrack</h1>
                <p>Checking session...</p>
            </main>
        )
    }

    if (!currentUserEmail) {
        return (
            <main>
                <h1>IssueTrack</h1>

                <Routes>
                    <Route
                        path="/"
                        element={
                            <>
                                <RegisterForm />
                                <LoginForm onLogin={setCurrentUserEmail} />
                            </>
                        }
                    />

                    <Route
                        path="*"
                        element={<Navigate to="/" replace />}
                    />
                </Routes>

                {error && <p role="alert">{error}</p>}
            </main>
        )
    }

    return (
        <AppShell
            currentUserEmail={currentUserEmail}
            loggingOut={loggingOut}
            projectListRefreshKey={projectListRefreshKey}
            onLogout={handleLogout}
        >
            <Routes>
                <Route path="/" element={<Home />} />

                <Route
                    path="/projects"
                    element={
                        <>
                            <ProjectList refreshKey={projectListRefreshKey} />

                            <CreateProjectForm
                                onProjectCreated={() =>
                                    setProjectListRefreshKey((current) => current + 1)
                                }
                            />
                        </>
                    }
                />

                <Route
                    path="/projects/:id"
                    element={<ProjectDetails />}
                />

                <Route
                    path="/projects/:projectId/issues/new"
                    element={<CreateIssuePage />}
                />

                <Route
                    path="/projects/:projectId/issues/:issueId"
                    element={<IssueDetails />}
                />

                <Route
                    path="*"
                    element={<Navigate to="/projects" replace />}
                />
            </Routes>

            {error && <p role="alert">{error}</p>}
        </AppShell>
    )
}

export default App
