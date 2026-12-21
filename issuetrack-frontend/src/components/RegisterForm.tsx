
import { useState, type FormEvent } from 'react'
import { register } from '../api/auth'

export default function RegisterForm() {
    const [email, setEmail] = useState('')
    const [displayName, setDisplayName] = useState('')
    const [password, setPassword] = useState('')

    const [loading, setLoading] = useState(false)
    const [error, setError] = useState('')
    const [success, setSuccess] = useState('')

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()

        setLoading(true)
        setError('')
        setSuccess('')

        try {
            const user = await register({
                email,
                displayName,
                password,
            })

            setSuccess(`Account created successfully for ${user.email}`)
            setPassword('')
        } catch (err) {
            setError(
                err instanceof Error ? err.message : 'Registration failed'
            )
        } finally {
            setLoading(false)
        }
    }

    return (
        <section className="auth-card">
            <h2>Create an account</h2>

            <form className="auth-form" onSubmit={handleSubmit}>
                <div className="auth-field">
                    <label htmlFor="displayName">Display name</label>
                    <input
                        id="displayName"
                        type="text"
                        value={displayName}
                        onChange={(event) => setDisplayName(event.target.value)}
                        placeholder="Enter your name"
                        required
                        maxLength={100}
                        autoComplete="name"
                        disabled={loading}
                    />
                </div>

                <div className="auth-field">
                    <label htmlFor="email">Email</label>
                    <input
                        id="email"
                        type="email"
                        value={email}
                        onChange={(event) => setEmail(event.target.value)}
                        placeholder="you@example.com"
                        required
                        disabled={loading}
                        autoComplete="email"
                    />
                </div>

                <div className="auth-field">
                    <label htmlFor="password">Password</label>
                    <input
                        id="password"
                        type="password"
                        value={password}
                        onChange={(event) => setPassword(event.target.value)}
                        placeholder="At least 12 characters"
                        required
                        minLength={12}
                        autoComplete="new-password"
                        disabled={loading}
                    />
                </div>

                <button
                    className="auth-submit"
                    type="submit"
                    disabled={loading}
                >
                    {loading ? 'Creating account...' : 'Create account'}
                </button>
            </form>

            {error && (
                <p className="auth-error" role="alert">
                    {error}
                </p>
            )}

            {success && (
                <p className="auth-success" role="status">
                    {success}
                </p>
            )}
        </section>
    )
}
