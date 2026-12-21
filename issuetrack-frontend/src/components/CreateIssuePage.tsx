
import { Link, useNavigate, useParams } from 'react-router'
import CreateIssueForm from './CreateIssueForm'
import './CreateIssuePage.css'

export default function CreateIssuePage() {
    const { projectId } = useParams()
    const navigate = useNavigate()

    if (!projectId) {
        return <p role="alert">Invalid project URL.</p>
    }

    return (
        <section className="create-issue-page">
            <header>
                <Link to={`/projects/${projectId}`}>
                    Back to project
                </Link>

                <h1>New issue</h1>
            </header>

            <CreateIssueForm
                projectId={projectId}
                onIssueCreated={() => {
                    navigate(`/projects/${projectId}`)
                }}
            />
        </section>
    )
}
