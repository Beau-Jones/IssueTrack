
import { getCsrfToken } from './auth'

export interface ProjectMember {
    userId: number
    displayName: string
    email: string
    role: 'OWNER' | 'MEMBER'
    joinedAt: string
}

export async function getProjectMembers(
    projectId: string
): Promise<ProjectMember[]> {
    const response = await fetch(
        `/api/projects/${encodeURIComponent(projectId)}/members`
    )

    if (!response.ok) {
        throw new Error('Failed to load project members')
    }

    return response.json() as Promise<ProjectMember[]>
}

export async function addProjectMember(
    projectId: string,
    email: string
): Promise<void> {
    const csrf = await getCsrfToken()

    const response = await fetch(
        `/api/projects/${encodeURIComponent(projectId)}/members`,
        {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                [csrf.headerName]: csrf.token,
            },
            credentials: 'same-origin',
            body: JSON.stringify({ email }),
        }
    )

    if (response.status === 403) {
        throw new Error('Only project owners can add members')
    }

    if (response.status === 404) {
        throw new Error('User or project not found')
    }

    if (response.status === 409) {
        throw new Error('User is already a project member')
    }

    if (!response.ok) {
        throw new Error('Failed to add project member')
    }
}
