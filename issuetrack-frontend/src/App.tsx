import {useEffect, useState} from 'react'
import {getCurrentUser, logout} from './api/auth'
import {Routes, Route, Navigate} from 'react-router'
import RegisterForm from './components/RegisterForm'
import LoginForm from './components/LoginForm'
import CreateProjectForm from './components/CreateProjectForm'
import ProjectList from './components/ProjectList'
import ProjectDetails from './components/ProjectDetails'
import IssueDetails from './components/IssueDetails'

function App() {
    const [currentUserEmail, setCurrentUserEmail] =
        useState<string | null>(null)

    const [checkingSession, setCheckingSession] = useState(true)
    const [loggingOut, setLoggingOut] = useState(false)
    const [error, setError] = useState('')
    const [projectListRefreshKey, setProjectListRefreshKey] = useState(0)

    // Check for an existing authenticated session when the app loads.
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

    return (
        <main>
            <h1>IssueTrack</h1>

            {currentUserEmail ? (
                <section>
                    <h2>Welcome to IssueTrack</h2>
                    <p>Logged in as: {currentUserEmail}</p>

                    <Routes>
                        <Route
                            path="/"
                            element={<Navigate to="/projects" replace/>}
                        />

                        <Route
                            path="/projects"
                            element={
                                <>
                                    <ProjectList refreshKey={projectListRefreshKey}/>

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
                            path="/projects/:projectId/issues/:issueId"
                            element={<IssueDetails />}
                        />

                        <Route
                            path="*"
                            element={<Navigate to="/projects" replace/>}
                        />
                    </Routes>

                    <button
                        onClick={handleLogout}
                        disabled={loggingOut}
                    >
                        {loggingOut ? 'Logging out...' : 'Log out'}
                    </button>
                </section>
            ) : (
                <Routes>
                    <Route
                        path="/"
                        element={
                            <>
                                <RegisterForm/>
                                <LoginForm onLogin={setCurrentUserEmail}/>
                            </>
                        }
                    />

                    <Route
                        path="*"
                        element={<Navigate to="/" replace/>}
                    />
                </Routes>
            )}

            {error && <p role="alert">{error}</p>}
        </main>
    )
}

export default App
