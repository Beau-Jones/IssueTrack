
export interface RegistrationRequest {
    email: string
    displayName: string
    password: string
}

export interface RegistrationResponse {
    id: number
    email: string
    displayName: string
}

export interface CurrentUser {
    email: string
}

interface CsrfToken {
    headerName: string
    parameterName: string
    token: string
}

interface ApiError {
    message: string
    fieldErrors?: Record<string, string>
}

async function handleResponse<T>(response: Response): Promise<T> {
    const data = await response.json()

    if (!response.ok) {
        const error = data as ApiError
        throw new Error(error.message || 'Request failed')
    }

    return data as T
}

export async function getCsrfToken(): Promise<CsrfToken> {
    const response = await fetch('/api/auth/csrf')
    return handleResponse<CsrfToken>(response)
}

export async function register(
    request: RegistrationRequest
): Promise<RegistrationResponse> {
    const response = await fetch('/api/auth/register', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        body: JSON.stringify(request),
    })

    return handleResponse<RegistrationResponse>(response)
}

export async function login(
    email: string,
    password: string
): Promise<void> {
    const csrf = await getCsrfToken()

    const response = await fetch('/api/auth/login', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
            [csrf.headerName]: csrf.token,
        },
        body: new URLSearchParams({ email, password }),
    })

    await handleResponse<{ message: string }>(response)
}

export async function getCurrentUser(): Promise<CurrentUser> {
    const response = await fetch('/api/auth/me')
    return handleResponse<CurrentUser>(response)
}

export async function logout(): Promise<void> {
    const csrf = await getCsrfToken()

    const response = await fetch('/api/auth/logout', {
        method: 'POST',
        headers: {
            [csrf.headerName]: csrf.token,
        },
    })

    await handleResponse<{ message: string }>(response)
}
