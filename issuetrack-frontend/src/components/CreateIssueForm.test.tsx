
import { beforeEach, describe, expect, it, vi } from 'vitest'
import {
    fireEvent,
    render,
    screen,
} from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { createIssue, type Issue } from '../api/issues'
import CreateIssueForm from './CreateIssueForm'

vi.mock('../api/issues', () => ({
    createIssue: vi.fn(),
}))

const createdIssue: Issue = {
    id: 10,
    projectId: 42,
    title: 'Fix login redirect',
    description: 'Investigate authentication',
    status: 'TODO',
    priority: 'MEDIUM',
    assigneeId: null,
    assigneeName: null,
    createdBy: 'owner@example.com',
    createdAt: '2026-12-21T10:00:00Z',
}

function renderForm(onIssueCreated = vi.fn()) {
    render(
        <MemoryRouter>
            <CreateIssueForm
                projectId="42"
                onIssueCreated={onIssueCreated}
            />
        </MemoryRouter>
    )

    return onIssueCreated
}

describe('CreateIssueForm', () => {
    beforeEach(() => {
        vi.resetAllMocks()
    })

    it('creates an issue and clears the form on success', async () => {
        const user = userEvent.setup()
        const onIssueCreated = vi.fn()

        vi.mocked(createIssue).mockResolvedValue(createdIssue)

        renderForm(onIssueCreated)

        await user.type(
            screen.getByLabelText('Issue title'),
            '  Fix login redirect  '
        )

        await user.type(
            screen.getByLabelText('Description'),
            'Investigate authentication'
        )

        await user.click(
            screen.getByRole('button', {
                name: 'Create issue',
            })
        )

        expect(createIssue).toHaveBeenCalledExactlyOnceWith(
            '42',
            {
                title: 'Fix login redirect',
                description: 'Investigate authentication',
            }
        )

        expect(
            await screen.findByRole('status')
        ).toHaveTextContent(
            'Issue #10 created successfully!'
        )

        expect(onIssueCreated).toHaveBeenCalledOnce()

        expect(
            screen.getByLabelText('Issue title')
        ).toHaveValue('')

        expect(
            screen.getByLabelText('Description')
        ).toHaveValue('')
    })

    it('requires an issue title', async () => {
        const user = userEvent.setup()

        renderForm()

        const titleInput = screen.getByLabelText('Issue title')

        await user.click(
            screen.getByRole('button', {
                name: 'Create issue',
            })
        )

        expect(titleInput).toBeInvalid()
        expect(createIssue).not.toHaveBeenCalled()
    })

    it('rejects whitespace-only issue titles', async () => {
        const user = userEvent.setup()

        renderForm()

        await user.type(
            screen.getByLabelText('Issue title'),
            '   '
        )

        await user.click(
            screen.getByRole('button', {
                name: 'Create issue',
            })
        )

        expect(createIssue).not.toHaveBeenCalled()
    })

    it('displays API errors and preserves form input', async () => {
        const user = userEvent.setup()

        vi.mocked(createIssue).mockRejectedValue(
            new Error('Issue creation failed')
        )

        const onIssueCreated = renderForm()

        await user.type(
            screen.getByLabelText('Issue title'),
            'Important issue'
        )

        await user.type(
            screen.getByLabelText('Description'),
            'Details that should not be lost'
        )

        await user.click(
            screen.getByRole('button', {
                name: 'Create issue',
            })
        )

        expect(
            await screen.findByRole('alert')
        ).toHaveTextContent('Issue creation failed')

        expect(
            screen.getByLabelText('Issue title')
        ).toHaveValue('Important issue')

        expect(
            screen.getByLabelText('Description')
        ).toHaveValue('Details that should not be lost')

        expect(onIssueCreated).not.toHaveBeenCalled()
    })

    it('prevents duplicate submissions while saving', async () => {
        const user = userEvent.setup()

        let resolveRequest!: (issue: Issue) => void

        const pendingRequest = new Promise<Issue>((resolve) => {
            resolveRequest = resolve
        })

        vi.mocked(createIssue).mockReturnValue(pendingRequest)

        const onIssueCreated = renderForm()

        await user.type(
            screen.getByLabelText('Issue title'),
            'Fix login redirect'
        )

        await user.click(
            screen.getByRole('button', {
                name: 'Create issue',
            })
        )

        const submittingButton = screen.getByRole('button', {
            name: 'Creating issue...',
        })

        expect(submittingButton).toBeDisabled()

        // Even a second submit event must not create another issue.
        const form = submittingButton.closest('form')

        expect(form).not.toBeNull()

        fireEvent.submit(form!)

        expect(createIssue).toHaveBeenCalledOnce()

        // Finish the pending request.
        resolveRequest(createdIssue)

        expect(
            await screen.findByRole('status')
        ).toHaveTextContent(
            'Issue #10 created successfully!'
        )

        expect(onIssueCreated).toHaveBeenCalledOnce()
    })
})
