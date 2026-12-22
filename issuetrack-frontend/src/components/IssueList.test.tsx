
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { getIssues, type Issue } from '../api/issues'
import IssueList from './IssueList'

vi.mock('../api/issues', () => ({
    getIssues: vi.fn(),
    updateIssueStatus: vi.fn(),
}))

vi.mock('./IssueBoard', () => ({
    default: ({ issues }: { issues: Issue[] }) => (
        <div data-testid="test-issue-board">
            {issues.map((issue) => (
                <div key={issue.id}>{issue.title}</div>
            ))}
        </div>
    ),
}))

const testIssues: Issue[] = [
    {
        id: 1,
        projectId: 42,
        title: 'Fix login redirect',
        description: null,
        status: 'TODO',
        priority: 'HIGH',
        assigneeId: 2,
        assigneeName: 'John',
        createdBy: 'owner@example.com',
        createdAt: '2026-12-20T10:00:00Z',
    },
    {
        id: 2,
        projectId: 42,
        title: 'Build dashboard',
        description: null,
        status: 'IN_PROGRESS',
        priority: 'MEDIUM',
        assigneeId: 3,
        assigneeName: 'Sarah',
        createdBy: 'owner@example.com',
        createdAt: '2026-12-20T11:00:00Z',
    },
    {
        id: 3,
        projectId: 42,
        title: 'Write documentation',
        description: null,
        status: 'DONE',
        priority: 'LOW',
        assigneeId: null,
        assigneeName: null,
        createdBy: 'owner@example.com',
        createdAt: '2026-12-20T12:00:00Z',
    },
]

function renderIssueList() {
    return render(
        <MemoryRouter>
            <IssueList projectId="42" refreshKey={0} />
        </MemoryRouter>
    )
}

describe('IssueList filtering', () => {
    beforeEach(() => {
        vi.clearAllMocks()
        vi.mocked(getIssues).mockResolvedValue(testIssues)
    })

    it('loads and displays all issues initially', async () => {
        renderIssueList()

        expect(
            await screen.findByRole('link', {
                name: 'Fix login redirect',
            })
        ).toBeInTheDocument()

        expect(
            screen.getByRole('link', {
                name: 'Build dashboard',
            })
        ).toBeInTheDocument()

        expect(
            screen.getByRole('link', {
                name: 'Write documentation',
            })
        ).toBeInTheDocument()

        expect(
            screen.getByText('Showing 3 of 3 issues')
        ).toBeInTheDocument()

        expect(getIssues).toHaveBeenCalledWith('42')
    })

    it('searches issue titles without case sensitivity', async () => {
        const user = userEvent.setup()
        renderIssueList()

        const search = await screen.findByRole('searchbox', {
            name: 'Search issues',
        })

        await user.type(search, 'LOGIN')

        expect(
            screen.getByRole('link', {
                name: 'Fix login redirect',
            })
        ).toBeInTheDocument()

        expect(
            screen.queryByRole('link', {
                name: 'Build dashboard',
            })
        ).not.toBeInTheDocument()

        expect(
            screen.getByText('Showing 1 of 3 issues')
        ).toBeInTheDocument()
    })

    it('combines status and priority filters', async () => {
        const user = userEvent.setup()
        renderIssueList()

        await screen.findByRole('searchbox', {
            name: 'Search issues',
        })

        await user.selectOptions(
            screen.getByLabelText('Status'),
            'IN_PROGRESS'
        )

        await user.selectOptions(
            screen.getByLabelText('Priority'),
            'MEDIUM'
        )

        expect(
            screen.getByRole('link', {
                name: 'Build dashboard',
            })
        ).toBeInTheDocument()

        expect(
            screen.queryByRole('link', {
                name: 'Fix login redirect',
            })
        ).not.toBeInTheDocument()

        expect(
            screen.getByText('Showing 1 of 3 issues')
        ).toBeInTheDocument()
    })

    it('filters by assignee, including unassigned issues', async () => {
        const user = userEvent.setup()
        renderIssueList()

        await screen.findByLabelText('Assignee')

        const assignee = screen.getByLabelText('Assignee')

        await user.selectOptions(assignee, '2')

        expect(
            screen.getByRole('link', {
                name: 'Fix login redirect',
            })
        ).toBeInTheDocument()

        expect(
            screen.getByText('Showing 1 of 3 issues')
        ).toBeInTheDocument()

        await user.selectOptions(assignee, 'UNASSIGNED')

        expect(
            screen.getByRole('link', {
                name: 'Write documentation',
            })
        ).toBeInTheDocument()

        expect(
            screen.queryByRole('link', {
                name: 'Fix login redirect',
            })
        ).not.toBeInTheDocument()
    })

    it('preserves filters when switching between List and Board', async () => {
        const user = userEvent.setup()
        renderIssueList()

        const search = await screen.findByRole('searchbox', {
            name: 'Search issues',
        })

        await user.type(search, 'dashboard')

        await user.click(
            screen.getByRole('button', { name: 'Board' })
        )

        const board = screen.getByTestId('test-issue-board')

        expect(
            within(board).getByText('Build dashboard')
        ).toBeInTheDocument()

        expect(
            within(board).queryByText('Fix login redirect')
        ).not.toBeInTheDocument()

        await user.click(
            screen.getByRole('button', { name: 'List' })
        )

        expect(search).toHaveValue('dashboard')

        expect(
            screen.getByRole('link', {
                name: 'Build dashboard',
            })
        ).toBeInTheDocument()

        expect(
            screen.getByText('Showing 1 of 3 issues')
        ).toBeInTheDocument()
    })

    it('shows an empty state and allows clearing filters', async () => {
        const user = userEvent.setup()
        renderIssueList()

        const search = await screen.findByRole('searchbox', {
            name: 'Search issues',
        })

        await user.type(search, 'nonexistent issue')

        expect(
            screen.getByText('No issues match your filters.')
        ).toBeInTheDocument()

        expect(
            screen.getByText('Showing 0 of 3 issues')
        ).toBeInTheDocument()

        await user.click(
            screen.getByRole('button', {
                name: 'Clear filters',
            })
        )

        expect(search).toHaveValue('')

        expect(
            screen.getByText('Showing 3 of 3 issues')
        ).toBeInTheDocument()

        expect(
            screen.getByRole('link', {
                name: 'Fix login redirect',
            })
        ).toBeInTheDocument()
    })
})
