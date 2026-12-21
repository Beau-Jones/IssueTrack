
import { useEffect, useState, type FormEvent } from 'react'
import {
    createIssueMessage,
    getIssueMessages,
    type IssueMessage,
} from '../api/issueMessages'

interface IssueDiscussionProps {
    projectId: string
    issueId: string
}

export default function IssueDiscussion({
                                            projectId,
                                            issueId,
                                        }: IssueDiscussionProps) {
    const [messages, setMessages] = useState<IssueMessage[] | null>(null)
    const [loadError, setLoadError] = useState('')
    const [content, setContent] = useState('')
    const [sending, setSending] = useState(false)
    const [postError, setPostError] = useState('')

    useEffect(() => {
        let cancelled = false

        getIssueMessages(projectId, issueId)
            .then((loadedMessages) => {
                if (!cancelled) {
                    setMessages(loadedMessages)
                }
            })
            .catch((err) => {
                if (!cancelled) {
                    setLoadError(
                        err instanceof Error
                            ? err.message
                            : 'Failed to load discussion'
                    )
                }
            })

        return () => {
            cancelled = true
        }
    }, [projectId, issueId])

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()

        if (sending || !content.trim()) {
            return
        }

        setSending(true)
        setPostError('')

        try {
            const message = await createIssueMessage(
                projectId,
                issueId,
                content
            )

            setMessages((current) =>
                current ? [...current, message] : [message]
            )

            setContent('')
        } catch (err) {
            setPostError(
                err instanceof Error
                    ? err.message
                    : 'Failed to post message'
            )
        } finally {
            setSending(false)
        }
    }

    return (
        <section>
            <h3>Discussion</h3>

            {loadError && <p role="alert">{loadError}</p>}

            {!messages && !loadError && (
                <p>Loading discussion...</p>
            )}

            {messages?.length === 0 && (
                <p>No messages yet. Start the discussion!</p>
            )}

            {messages && (
                <div>
                    {messages.map((message) => (
                        <article key={message.id}>
                            <p>
                                <strong>{message.authorName}</strong>
                                {' — '}
                                <time dateTime={message.createdAt}>
                                    {new Date(message.createdAt).toLocaleString()}
                                </time>
                            </p>

                            <p style={{ whiteSpace: 'pre-wrap' }}>
                                {message.content}
                            </p>
                        </article>
                    ))}
                </div>
            )}

            <form onSubmit={handleSubmit}>
                <div>
                    <label htmlFor="discussion-message">
                        New message
                    </label>

                    <textarea
                        id="discussion-message"
                        value={content}
                        onChange={(event) => setContent(event.target.value)}
                        placeholder="Write a message..."
                        maxLength={2000}
                        rows={3}
                        disabled={sending || !messages}
                    />
                </div>

                {postError && <p role="alert">{postError}</p>}

                <button
                    type="submit"
                    disabled={sending || !messages || !content.trim()}
                >
                    {sending ? 'Posting...' : 'Post message'}
                </button>
            </form>
        </section>
    )
}
