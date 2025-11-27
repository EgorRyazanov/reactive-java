const API_BASE_URL = (import.meta.env.VITE_API_URL as string | undefined) ?? ''

const resolveUrl = (path: string) => (path.startsWith('http') ? path : `${API_BASE_URL}${path}`)

async function requestJson<T>(path: string, options?: RequestInit) {
  const response = await fetch(resolveUrl(path), options)
  if (!response.ok) {
    const message = `Запрос не удался (${response.status})`
    throw new Error(message)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return (await response.json()) as T
}

async function getJson<T>(path: string) {
  return requestJson<T>(path, { method: 'GET' })
}

async function postJson<T>(path: string, body?: unknown) {
  return requestJson<T>(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: body ? JSON.stringify(body) : undefined,
  })
}

const createEventStream = (path: string) => new EventSource(resolveUrl(path))

export const apiClient = {
  getJson,
  postJson,
  createEventStream,
  apiBaseUrl: API_BASE_URL,
}
