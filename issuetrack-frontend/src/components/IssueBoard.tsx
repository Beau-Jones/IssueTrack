
import {
    DragDropProvider,
    useDraggable,
    useDroppable,
} from '@dnd-kit/react'
import {
    Feedback,
    PointerSensor,
    PointerActivationConstraints,
} from '@dnd-kit/dom'
import { closestCenter } from '@dnd-kit/collision'
import { Link } from 'react-router'
import type { Issue } from '../api/issues'
import './IssueBoard.css'

interface IssueBoardProps {
    projectId: string
    issues: Issue[]
    onStatusChange: (
        issueId: number,
        status: Issue['status']
    ) => Promise<void>
    updatingIssueId: number | null
}

type IssueStatus = Issue['status']

const columns: { status: IssueStatus; label: string }[] = [
    { status: 'TODO', label: 'To do' },
    { status: 'IN_PROGRESS', label: 'In progress' },
    { status: 'DONE', label: 'Done' },
]

const priorityLabels: Record<Issue['priority'], string> = {
    LOW: 'Low',
    MEDIUM: 'Medium',
    HIGH: 'High',
}

const priorityRank: Record<Issue['priority'], number> = {
    HIGH: 0,
    MEDIUM: 1,
    LOW: 2,
}

function DraggableIssueCard({
                                issue,
                                projectId,
                                updatingIssueId,
                            }: {
    issue: Issue
    projectId: string
    updatingIssueId: number | null
}) {
    const isUpdating = updatingIssueId === issue.id

    const { ref, isDragging } = useDraggable({
        id: issue.id,
        disabled: updatingIssueId !== null,
    })

    return (
        <article
            ref={ref}
            className={`issue-board-card issue-board-card--draggable ${
                isDragging ? 'issue-board-card--dragging' : ''
            } ${
                isUpdating ? 'issue-board-card--updating' : ''
            }`}
            aria-busy={isUpdating}
        >
            <Link
                to={`/projects/${projectId}/issues/${issue.id}`}
                className="issue-board-card-title"
                draggable={false}
            >
                {issue.title}
            </Link>

            <div className="issue-board-card-meta">
                <span>{priorityLabels[issue.priority]}</span>
                <span>{issue.assigneeName ?? 'Unassigned'}</span>
            </div>

            {isUpdating && (
                <span className="issue-board-saving" role="status">
                    Saving...
                </span>
            )}
        </article>
    )
}

function BoardColumn({
                         status,
                         label,
                         projectId,
                         issues,
                         updatingIssueId,
                     }: {
    status: IssueStatus
    label: string
    projectId: string
    issues: Issue[]
    updatingIssueId: number | null
}) {
    const { ref, isDropTarget } = useDroppable({
        id: status,
        disabled: updatingIssueId !== null,
        collisionDetector: closestCenter,
    })

    const columnIssues = issues
        .filter((issue) => issue.status === status)
        .sort((a, b) => {
            const priorityDifference =
                priorityRank[a.priority] - priorityRank[b.priority]

            if (priorityDifference !== 0) {
                return priorityDifference
            }

            const dateDifference =
                new Date(a.createdAt).getTime() -
                new Date(b.createdAt).getTime()

            return dateDifference || a.id - b.id
        })

    return (
        <section
            ref={ref}
            className={`issue-board-column ${
                isDropTarget
                    ? 'issue-board-column--drop-target'
                    : ''
            }`}
        >
            <header className="issue-board-column-header">
                <h3>{label}</h3>

                <span className="issue-board-count">
                    {columnIssues.length}
                </span>
            </header>

            <div className="issue-board-cards">
                {columnIssues.map((issue) => (
                    <DraggableIssueCard
                        key={issue.id}
                        issue={issue}
                        projectId={projectId}
                        updatingIssueId={updatingIssueId}
                    />
                ))}

                {columnIssues.length === 0 && (
                    <p className="issue-board-empty">
                        No issues
                    </p>
                )}
            </div>
        </section>
    )
}

export default function IssueBoard({
                                       projectId,
                                       issues,
                                       onStatusChange,
                                       updatingIssueId,
                                   }: IssueBoardProps) {
    return (
        <DragDropProvider
            plugins={(defaults) => [
                ...defaults,
                Feedback.configure({
                    dropAnimation: null,
                }),
            ]}
            sensors={(defaults) => [
                ...defaults.filter(
                    (sensor) => sensor !== PointerSensor
                ),
                PointerSensor.configure({
                    activationConstraints: [
                        new PointerActivationConstraints.Distance({
                            value: 6,
                        }),
                    ],
                    preventActivation: (event) => {
                        const target = event.target

                        return (
                            target instanceof Element &&
                            target.closest(
                                'button, input, select, textarea'
                            ) !== null
                        )
                    },
                }),
            ]}
            onDragEnd={({ operation, canceled }) => {
                if (canceled || updatingIssueId !== null) {
                    return
                }

                const sourceId = operation.source?.id
                const targetId = operation.target?.id

                if (typeof sourceId !== 'number') {
                    return
                }

                const issue = issues.find(
                    (item) => item.id === sourceId
                )

                const targetColumn = columns.find(
                    (column) => column.status === targetId
                )

                if (
                    !issue ||
                    !targetColumn ||
                    issue.status === targetColumn.status
                ) {
                    return
                }

                void onStatusChange(
                    issue.id,
                    targetColumn.status
                )
            }}
        >
            <div className="issue-board">
                {columns.map((column) => (
                    <BoardColumn
                        key={column.status}
                        status={column.status}
                        label={column.label}
                        projectId={projectId}
                        issues={issues}
                        updatingIssueId={updatingIssueId}
                    />
                ))}
            </div>
        </DragDropProvider>
    )
}
