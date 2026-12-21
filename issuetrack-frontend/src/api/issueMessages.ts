
import { getCsrfToken } from './auth'

export interface IssueMessage {
    id: number
    issueId: number
    authorName: string
    content: string
    createdAt: string
}

export async function getIssueMessages(
    projectId: string,
    issueId: string
): Promise<IssueMessage[]> {
    const response = await fetch(
        `/api/projects/${encodeURIComponent(projectId)}/issues/${encodeURIComponent(issueId)}/messages`
    )

    if (!response.ok) {
        throw new Error('Failed to load discussion')
    }

    return response.json() as Promise<IssueMessage[]>
}

export async function createIssueMessage(
    projectId: string,
    issueId: string,
    content: string
): Promise<IssueMessage> {
    const csrf = await getCsrfToken()

    const response = await fetch(
        `/api/projects/${encodeURIComponent(projectId)}/issues/${encodeURIComponent(issueId)}/messages`,
        {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                [csrf.headerName]: csrf.token,
            },
            credentials: 'same-origin',
            body: JSON.stringify({ content }),
        }
    )

    if (!response.ok) {
        throw new Error('Failed to post message')
    }

    return response.json() as Promise<IssueMessage>
}
