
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
    assigneeId: number | null
    assigneeName: string | null
}

export interface CreateIssueRequest {
    title: string
    description: string
}

export interface UpdateIssueRequest {
    title: string
    description: string | null
    status: Issue['status']
    priority: Issue['priority']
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

export async function getIssue(
    projectId: string,
    issueId: string
): Promise<Issue> {
    const response = await fetch(
        `/api/projects/${encodeURIComponent(projectId)}/issues/${encodeURIComponent(issueId)}`
    )

    if (response.status === 404) {
        throw new Error('Issue not found or access denied')
    }

    if (!response.ok) {
        throw new Error('Failed to load issue')
    }

    return response.json() as Promise<Issue>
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

export async function updateIssue(
    projectId: string,
    issueId: string,
    request: UpdateIssueRequest
): Promise<Issue> {
    const csrf = await getCsrfToken()

    const response = await fetch(
        `/api/projects/${encodeURIComponent(projectId)}/issues/${encodeURIComponent(issueId)}`,
        {
            method: 'PATCH',
            headers: {
                'Content-Type': 'application/json',
                [csrf.headerName]: csrf.token,
            },
            credentials: 'same-origin',
            body: JSON.stringify(request),
        }
    )

    if (response.status === 404) {
        throw new Error('Issue not found or access denied')
    }

    if (!response.ok) {
        throw new Error('Failed to update issue')
    }

    return response.json() as Promise<Issue>
}

export async function assignIssue(
    projectId: string,
    issueId: string,
    assigneeId: number | null
): Promise<Issue> {
    const csrf = await getCsrfToken()

    const response = await fetch(
        `/api/projects/${encodeURIComponent(projectId)}/issues/${encodeURIComponent(issueId)}/assignee`,
        {
            method: 'PATCH',
            headers: {
                'Content-Type': 'application/json',
                [csrf.headerName]: csrf.token,
            },
            credentials: 'same-origin',
            body: JSON.stringify({ assigneeId }),
        }
    )

    if (response.status === 400) {
        throw new Error('Assignee must be a project member')
    }

    if (response.status === 404) {
        throw new Error('Issue not found or access denied')
    }

    if (!response.ok) {
        throw new Error('Failed to update issue assignment')
    }

    return response.json() as Promise<Issue>
}

export async function updateIssueStatus(
    projectId: string,
    issueId: string,
    status: Issue['status']
): Promise<Issue> {
    const csrf = await getCsrfToken()

    const response = await fetch(
        `/api/projects/${encodeURIComponent(projectId)}/issues/${encodeURIComponent(issueId)}/status`,
        {
            method: 'PATCH',
            headers: {
                'Content-Type': 'application/json',
                [csrf.headerName]: csrf.token,
            },
            credentials: 'same-origin',
            body: JSON.stringify({ status }),
        }
    )

    if (response.status === 401) {
        throw new Error('Your session has expired. Please log in again.')
    }

    if (response.status === 404) {
        throw new Error('Issue not found or access denied')
    }

    if (!response.ok) {
        throw new Error('Failed to update issue status')
    }

    return response.json() as Promise<Issue>
}

export async function deleteIssue(
    projectId: string,
    issueId: string
): Promise<void> {
    const csrf = await getCsrfToken()

    const response = await fetch(
        `/api/projects/${encodeURIComponent(projectId)}/issues/${encodeURIComponent(issueId)}`,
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
        throw new Error('Only project owners can delete issues')
    }

    if (response.status === 404) {
        throw new Error('Issue not found or access denied')
    }

    if (!response.ok) {
        throw new Error('Failed to delete issue')
    }
}



