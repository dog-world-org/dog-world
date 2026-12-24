/** An error reply from the server. `code` is a fixed name that the i18n file has a message for. */
export class ApiError extends Error {
  status: number
  code: string

  constructor(status: number, code: string) {
    super(`Request failed with status ${status} (${code})`)
    this.status = status
    this.code = code
  }
}

export function jsonRequest(method: string, body?: unknown): RequestInit {
  if (body === undefined) return { method }
  return { method, headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }
}

/** Returns the JSON of a good reply (nothing for an empty one) and throws ApiError otherwise. */
export async function readReply<T>(response: Response): Promise<T> {
  const text = await response.text()
  const body = text ? JSON.parse(text) : undefined
  if (!response.ok) throw new ApiError(response.status, body?.code ?? 'unknown')
  return body as T
}

/** For calls that need no access token. */
export async function publicPost(path: string, body?: unknown): Promise<void> {
  await readReply(await fetch(path, jsonRequest('POST', body)))
}

export async function fetchPing(): Promise<{ status: string }> {
  return readReply(await fetch('/api/v1/ping'))
}

/** GET a public address and return its JSON. */
export async function getJson<T>(path: string): Promise<T> {
  return readReply<T>(await fetch(path))
}

/** GET one public item: null when the server says it does not exist (404). */
export async function getOne<T>(path: string): Promise<T | null> {
  const response = await fetch(path)
  if (response.status === 404) return null
  return readReply<T>(response)
}

/** A source as every content page shows it. */
export type Source = { url: string; title: string; date: string | null }

/** Who checked a piece of medical content; null means "vet review pending". */
export type Reviewer = { name: string; registrationNo: string | null; reviewedAt: string }
