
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
        <section>
            <h2>Create an account</h2>

            <form onSubmit={handleSubmit}>
                <div>
                    <label htmlFor="displayName">Display name</label>
                    <input
                        id="displayName"
                        type="text"
                        value={displayName}
                        onChange={(event) => setDisplayName(event.target.value)}
                        required
                        maxLength={100}
                    />
                </div>

                <div>
                    <label htmlFor="email">Email</label>
                    <input
                        id="email"
                        type="email"
                        value={email}
                        onChange={(event) => setEmail(event.target.value)}
                        required
                    />
                </div>

                <div>
                    <label htmlFor="password">Password</label>
                    <input
                        id="password"
                        type="password"
                        value={password}
                        onChange={(event) => setPassword(event.target.value)}
                        required
                        minLength={12}
                        autoComplete="new-password"
                    />
                </div>

                <button type="submit" disabled={loading}>
                    {loading ? 'Creating account...' : 'Register'}
                </button>
            </form>

            {error && <p role="alert">{error}</p>}
            {success && <p role="status">{success}</p>}
        </section>
    )
}
