
import { getCsrfToken } from './auth'

export interface CreateProjectRequest {
    name: string
    description: string
}

export interface Project {
    id: number
    name: string
    description: string | null
}

export async function createProject(
    request: CreateProjectRequest
): Promise<Project> {
    const csrf = await getCsrfToken()

    const response = await fetch('/api/projects', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify(request),
    })

    if (!response.ok) {
        const error = await response.json()
        throw new Error(error.message || 'Project creation failed')
    }

    return response.json() as Promise<Project>
}

export async function getProjects(): Promise<Project[]> {
    const response = await fetch('/api/projects')

    if (!response.ok) {
        throw new Error('Failed to load projects')
    }

    return response.json() as Promise<Project[]>
}

export async function getProject(id: string): Promise<Project> {
    const response = await fetch(
        `/api/projects/${encodeURIComponent(id)}`
    )

    if (response.status === 404) {
        throw new Error('Project not found or access denied')
    }

    if (!response.ok) {
        throw new Error('Failed to load project')
    }

    return response.json() as Promise<Project>
}

export async function deleteProject(
    projectId: string
): Promise<void> {
    const csrf = await getCsrfToken()

    const response = await fetch(
        `/api/projects/${encodeURIComponent(projectId)}`,
        {
            method: 'DELETE',
            headers: {
                [csrf.headerName]: csrf.token,
            },
            credentials: 'same-origin',
        }
    )

    if (response.status === 401) {
        throw new Error('Your session has expired. Please log in again.')
    }

    if (response.status === 403) {
        throw new Error('Only project owners can delete projects')
    }

    if (response.status === 404) {
        throw new Error('Project not found or access denied')
    }

    if (!response.ok) {
        throw new Error('Failed to delete project')
    }
}



