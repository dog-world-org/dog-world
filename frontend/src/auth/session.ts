/*
 * The signed-in session of this browser tab.
 *
 * The access token is kept only in this module's memory: never in localStorage or a readable cookie.
 * The refresh token is an HttpOnly cookie that this code cannot see. After a page reload, or shortly
 * before the access token expires, /auth/refresh turns that cookie into a new access token.
 */
import { jsonRequest, readReply } from '../api'

export type RefreshResult = 'ok' | 'rejected' | 'unreachable'
export type SessionEvent = 'signedIn' | 'signedOut'

type TokenReply = { accessToken: string; expiresInSeconds: number }

const REFRESH_EARLY_SECONDS = 60
const RETRY_SECONDS = 30

let accessToken: string | null = null
let timer: ReturnType<typeof setTimeout> | undefined
let refreshing: Promise<RefreshResult> | null = null

const listeners = new Set<(event: SessionEvent) => void>()

// Tells the other tabs about signing in and out. No token is sent.
const channel = 'BroadcastChannel' in globalThis ? new BroadcastChannel('dogworld-auth') : null
channel?.addEventListener('message', (message: MessageEvent<SessionEvent>) => {
  if (message.data === 'signedOut') forget()
  notify(message.data)
})

export function onSessionChange(listener: (event: SessionEvent) => void) {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

function notify(event: SessionEvent) {
  listeners.forEach((listener) => listener(event))
}

/** Drops the access token of this tab. */
export function forget() {
  accessToken = null
  clearTimeout(timer)
}

/** After the account was deleted: the server has already ended every sign-in. */
export function accountDeleted() {
  ended()
}

function ended() {
  forget()
  notify('signedOut')
  channel?.postMessage('signedOut')
}

function use(reply: TokenReply) {
  accessToken = reply.accessToken
  refreshIn(Math.max(reply.expiresInSeconds - REFRESH_EARLY_SECONDS, RETRY_SECONDS))
}

function refreshIn(seconds: number) {
  clearTimeout(timer)
  timer = setTimeout(async () => {
    if ((await refresh()) === 'unreachable') refreshIn(RETRY_SECONDS)
  }, seconds * 1000)
}

/**
 * The refresh cookie works only once, so only one tab may use it at a time.
 * The lock makes the other tabs wait, and they then send the new cookie.
 */
function oneTabAtATime<T>(task: () => Promise<T>): Promise<T> {
  if (!navigator.locks) return task()
  return navigator.locks.request('dogworld-refresh', task)
}

export function refresh(): Promise<RefreshResult> {
  refreshing ??= oneTabAtATime(requestRefresh).finally(() => {
    refreshing = null
  })
  return refreshing
}

async function requestRefresh(): Promise<RefreshResult> {
  try {
    const response = await fetch('/api/v1/auth/refresh', { method: 'POST' })
    // 204: this browser has no sign-in cookie.
    if (response.status === 204) {
      if (accessToken) ended()
      return 'rejected'
    }
    if (response.ok) {
      use(await response.json())
      return 'ok'
    }
    if (response.status !== 401) return 'unreachable'
    if (accessToken) ended()
    return 'rejected'
  } catch {
    return 'unreachable'
  }
}

/** A call that needs the user to be signed in. On "401" it refreshes and tries once more. */
export async function authFetch<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
  return readReply<T>(await authRequest(path, jsonRequest(method, body)))
}

/**
 * The same, for any request (an upload, a picture): gives back the reply as it is, good or not.
 */
export async function authRequest(path: string, request: RequestInit = {}): Promise<Response> {
  const send = () => {
    const headers = new Headers(request.headers)
    if (accessToken) headers.set('Authorization', `Bearer ${accessToken}`)
    return fetch(path, { ...request, headers })
  }

  let response = await send()
  if (response.status === 401 && (await refresh()) === 'ok') {
    response = await send()
  }
  if (response.status === 401 && accessToken) ended()
  return response
}

export async function signIn(email: string, password: string, rememberMe: boolean) {
  const response = await fetch(
    '/api/v1/auth/signin',
    jsonRequest('POST', { email, password, rememberMe }),
  )
  use(await readReply<TokenReply>(response))
  channel?.postMessage('signedIn')
}

/** Throws when the server did not confirm, because the cookie would sign the user in again. */
export async function signOut() {
  await oneTabAtATime(async () => {
    await readReply(await fetch('/api/v1/auth/signout', { method: 'POST' }))
    ended()
  })
}

export async function signOutAll() {
  await authFetch('/api/v1/auth/signout-all', 'POST')
  ended()
}
