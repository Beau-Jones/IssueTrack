
import { getCsrfToken } from './auth'

export interface Issue {
    id: number
    projectId: number
    title: string
    description: string | null
    status: 'TODO' | 'IN_PROGRESS' | 'DONE'
    priority: 'LOW' | 'MEDIUM' | 'HIGH'
    createdBy: string
    createdAt: string
}

export interface CreateIssueRequest {
    title: string
    description: string
}

export async function getIssues(
    projectId: string
): Promise<Issue[]> {
    const response = await fetch(
        `/api/projects/${encodeURIComponent(projectId)}/issues`
    )

    if (!response.ok) {
        throw new Error('Failed to load issues')
    }

    return response.json() as Promise<Issue[]>
}

export async function createIssue(
    projectId: string,
    request: CreateIssueRequest
): Promise<Issue> {
    const csrf = await getCsrfToken()

    const response = await fetch(
        `/api/projects/${encodeURIComponent(projectId)}/issues`,
        {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                [csrf.headerName]: csrf.token,
            },
            body: JSON.stringify(request),
        }
    )

    if (!response.ok) {
        throw new Error('Issue creation failed')
    }

    return response.json() as Promise<Issue>
}
