
import { beforeAll, describe, expect, it, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import DeleteConfirmationDialog from './DeleteConfirmationDialog'

// jsdom does not fully implement native dialog methods.
// These shims let us test our React dialog behavior.
beforeAll(() => {
    HTMLDialogElement.prototype.showModal = function () {
        this.setAttribute('open', '')
    }

    HTMLDialogElement.prototype.close = function () {
        this.removeAttribute('open')
    }
})

describe('DeleteConfirmationDialog', () => {
    it('displays the warning and allows cancellation', async () => {
        const user = userEvent.setup()
        const onClose = vi.fn()
        const onConfirm = vi.fn()

        render(
            <DeleteConfirmationDialog
                title="Delete issue"
                description="This issue will be permanently deleted."
                confirmLabel="Delete issue"
                busy={false}
                error=""
                onClose={onClose}
                onConfirm={onConfirm}
            />
        )

        expect(
            screen.getByRole('heading', { name: 'Delete issue' })
        ).toBeInTheDocument()

        expect(
            screen.getByText(
                'This issue will be permanently deleted.'
            )
        ).toBeInTheDocument()

        await user.click(
            screen.getByRole('button', { name: 'Cancel' })
        )

        expect(onClose).toHaveBeenCalledOnce()
        expect(onConfirm).not.toHaveBeenCalled()
    })

    it('confirms issue deletion without requiring typed text', async () => {
        const user = userEvent.setup()
        const onConfirm = vi.fn()

        render(
            <DeleteConfirmationDialog
                title="Delete issue"
                description="This action cannot be undone."
                confirmLabel="Delete issue"
                busy={false}
                error=""
                onClose={vi.fn()}
                onConfirm={onConfirm}
            />
        )

        const deleteButton = screen.getByRole('button', {
            name: 'Delete issue',
        })

        expect(deleteButton).toBeEnabled()

        await user.click(deleteButton)

        expect(onConfirm).toHaveBeenCalledOnce()
    })

    it('requires the exact project name before allowing deletion', async () => {
        const user = userEvent.setup()
        const onConfirm = vi.fn()

        render(
            <DeleteConfirmationDialog
                title="Delete project"
                description="All project data will be deleted."
                confirmLabel="Delete project"
                requiredName="Website Redesign"
                busy={false}
                error=""
                onClose={vi.fn()}
                onConfirm={onConfirm}
            />
        )

        const deleteButton = screen.getByRole('button', {
            name: 'Delete project',
        })

        const confirmationInput = screen.getByRole('textbox')

        // Deletion must initially be disabled.
        expect(deleteButton).toBeDisabled()

        // Partial names must not be accepted.
        await user.type(confirmationInput, 'Website')

        expect(deleteButton).toBeDisabled()

        // The complete, exact name enables deletion.
        await user.clear(confirmationInput)
        await user.type(confirmationInput, 'Website Redesign')

        expect(deleteButton).toBeEnabled()

        await user.click(deleteButton)

        expect(onConfirm).toHaveBeenCalledOnce()
    })

    it('prevents interaction while deletion is running', () => {
        const onConfirm = vi.fn()
        const onClose = vi.fn()

        render(
            <DeleteConfirmationDialog
                title="Delete issue"
                description="Deleting the selected issue."
                confirmLabel="Delete issue"
                busy={true}
                error=""
                onClose={onClose}
                onConfirm={onConfirm}
            />
        )

        expect(
            screen.getByRole('button', { name: 'Deleting...' })
        ).toBeDisabled()

        expect(
            screen.getByRole('button', { name: 'Cancel' })
        ).toBeDisabled()

        expect(onConfirm).not.toHaveBeenCalled()
    })

    it('allows Escape to cancel when deletion is not running', () => {
        const onClose = vi.fn()

        render(
            <DeleteConfirmationDialog
                title="Delete issue"
                description="This action cannot be undone."
                confirmLabel="Delete issue"
                busy={false}
                error=""
                onClose={onClose}
                onConfirm={vi.fn()}
            />
        )

        fireEvent(
            screen.getByRole('dialog'),
            new Event('cancel', {
                bubbles: true,
                cancelable: true,
            })
        )

        expect(onClose).toHaveBeenCalledOnce()
    })

    it('displays deletion errors', () => {
        render(
            <DeleteConfirmationDialog
                title="Delete issue"
                description="This action cannot be undone."
                confirmLabel="Delete issue"
                busy={false}
                error="Failed to delete issue"
                onClose={vi.fn()}
                onConfirm={vi.fn()}
            />
        )

        expect(
            screen.getByRole('alert')
        ).toHaveTextContent('Failed to delete issue')
    })
})
