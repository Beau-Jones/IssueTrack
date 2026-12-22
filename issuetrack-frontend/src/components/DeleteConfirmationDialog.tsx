
import { useEffect, useId, useRef, useState } from 'react'
import './DeleteConfirmationDialog.css'

interface DeleteConfirmationDialogProps {
    title: string
    description: string
    confirmLabel: string
    requiredName?: string
    busy: boolean
    error: string
    onClose: () => void
    onConfirm: () => void | Promise<void>
}

export default function DeleteConfirmationDialog({
                                                     title,
                                                     description,
                                                     confirmLabel,
                                                     requiredName,
                                                     busy,
                                                     error,
                                                     onClose,
                                                     onConfirm,
                                                 }: DeleteConfirmationDialogProps) {
    const dialogRef = useRef<HTMLDialogElement>(null)
    const cancelRef = useRef<HTMLButtonElement>(null)
    const headingId = useId()
    const descriptionId = useId()
    const inputId = useId()

    const [confirmationText, setConfirmationText] = useState('')

    useEffect(() => {
        const dialog = dialogRef.current

        if (!dialog) {
            return
        }

        dialog.showModal()
        cancelRef.current?.focus()

        return () => {
            dialog.close()
        }
    }, [])

    const canDelete =
        !busy &&
        (requiredName === undefined ||
            confirmationText === requiredName)

    function handleCancel(event: React.SyntheticEvent<HTMLDialogElement>) {
        event.preventDefault()

        if (!busy) {
            onClose()
        }
    }

    return (
        <dialog
            ref={dialogRef}
            className="delete-confirmation-dialog"
            aria-labelledby={headingId}
            aria-describedby={descriptionId}
            onCancel={handleCancel}
        >
            <div className="delete-confirmation-content">
                <h2 id={headingId}>{title}</h2>

                <p
                    id={descriptionId}
                    className="delete-confirmation-description"
                >
                    {description}
                </p>

                {requiredName !== undefined && (
                    <div className="delete-confirmation-field">
                        <label htmlFor={inputId}>
                            Type <strong>{requiredName}</strong> to confirm
                        </label>

                        <input
                            id={inputId}
                            type="text"
                            value={confirmationText}
                            onChange={(event) =>
                                setConfirmationText(event.target.value)
                            }
                            disabled={busy}
                            autoComplete="off"
                            spellCheck={false}
                        />
                    </div>
                )}

                {error && (
                    <p
                        role="alert"
                        className="delete-confirmation-error"
                    >
                        {error}
                    </p>
                )}

                <div className="delete-confirmation-actions">
                    <button
                        ref={cancelRef}
                        type="button"
                        className="delete-confirmation-cancel"
                        onClick={onClose}
                        disabled={busy}
                    >
                        Cancel
                    </button>

                    <button
                        type="button"
                        className="delete-confirmation-submit"
                        onClick={() => {
                            void onConfirm()
                        }}
                        disabled={!canDelete}
                    >
                        {busy ? 'Deleting...' : confirmLabel}
                    </button>
                </div>
            </div>
        </dialog>
    )
}
