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
