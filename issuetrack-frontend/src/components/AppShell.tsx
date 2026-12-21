
import type { ReactNode } from 'react'
import { Link, NavLink } from 'react-router'
import SidebarProjects from './SidebarProjects'
import './AppShell.css'

interface AppShellProps {
    currentUserEmail: string
    loggingOut: boolean
    projectListRefreshKey: number
    onLogout: () => void
    children: ReactNode
}

export default function AppShell({
                                     currentUserEmail,
                                     loggingOut,
                                     projectListRefreshKey,
                                     onLogout,
                                     children,
                                 }: AppShellProps) {
    return (
        <div className="app-shell">
            <header className="app-header">
                <Link to="/projects" className="app-brand">
                    IssueTrack
                </Link>

                <div className="app-account">
                    <span>{currentUserEmail}</span>

                    <button
                        type="button"
                        onClick={onLogout}
                        disabled={loggingOut}
                    >
                        {loggingOut ? 'Logging out...' : 'Log out'}
                    </button>
                </div>
            </header>

            <div className="app-layout">
                <aside className="app-sidebar">
                    <nav aria-label="Main navigation">
                        <NavLink
                            to="/"
                            end
                            className={({ isActive }) =>
                                isActive
                                    ? 'app-nav-link app-nav-link--active'
                                    : 'app-nav-link'
                            }
                        >
                            Home
                        </NavLink>
                        <NavLink
                            to="/projects"
                            end
                            className={({ isActive }) =>
                                isActive
                                    ? 'app-nav-link app-nav-link--active'
                                    : 'app-nav-link'
                            }
                        >
                            Projects
                        </NavLink>
                    </nav>

                    <SidebarProjects refreshKey={projectListRefreshKey} />
                </aside>

                <main className="app-content">
                    {children}
                </main>
            </div>
        </div>
    )
}
