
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
