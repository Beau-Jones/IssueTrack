
import { useState, type FormEvent } from 'react'
import { login, getCurrentUser } from '../api/auth'

interface LoginFormProps {
    onLogin: (email: string) => void
}

export default function LoginForm({ onLogin }: LoginFormProps) {
    const [email, setEmail] = useState('')
    const [password, setPassword] = useState('')
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState('')

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()

        setLoading(true)
        setError('')

        try {
            await login(email, password)

            const user = await getCurrentUser()

            setPassword('')
            onLogin(user.email)
        } catch (err) {
            setError(
                err instanceof Error ? err.message : 'Login failed'
            )
        } finally {
            setLoading(false)
        }
    }

    return (
        <section className="auth-card">
            <h2>Welcome back</h2>

            <form className="auth-form" onSubmit={handleSubmit}>
                <div className="auth-field">
                    <label htmlFor="loginEmail">Email</label>
                    <input
                        id="loginEmail"
                        type="email"
                        value={email}
                        onChange={(event) => setEmail(event.target.value)}
                        autoComplete="username"
                        placeholder="you@example.com"
                        required
                        disabled={loading}
                    />
                </div>

                <div className="auth-field">
                    <label htmlFor="loginPassword">Password</label>
                    <input
                        id="loginPassword"
                        type="password"
                        value={password}
                        onChange={(event) => setPassword(event.target.value)}
                        autoComplete="current-password"
                        placeholder="Enter your password"
                        required
                        disabled={loading}
                    />
                </div>

                <button
                    className="auth-submit"
                    type="submit"
                    disabled={loading}
                >
                    {loading ? 'Logging in...' : 'Log in'}
                </button>
            </form>

            {error && (
                <p className="auth-error" role="alert">
                    {error}
                </p>
            )}
        </section>
    )
}
