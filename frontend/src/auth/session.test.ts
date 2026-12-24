import { afterEach, expect, test, vi } from 'vitest'
import { DENIED, EMPTY, FAILED, fakeServer, sentBody, TOKEN } from '../test-utils'
import { authFetch, forget, onSessionChange, refresh, signIn, signOut, signOutAll } from './session'

afterEach(() => {
  forget()
  vi.useRealTimers()
  Reflect.deleteProperty(navigator, 'locks')
})

/** Signs in and returns a spy that hears about later sign-ins and sign-outs. */
async function signedInListener() {
  fakeServer({ 'POST /api/v1/auth/refresh': TOKEN })
  await refresh()
  const listener = vi.fn()
  onSessionChange(listener)
  return listener
}

test('several callers share one refresh, because the cookie works only once', async () => {
  const fetch = fakeServer({ 'POST /api/v1/auth/refresh': TOKEN })

  await Promise.all([refresh(), refresh(), refresh()])

  expect(fetch).toHaveBeenCalledTimes(1)
})

test('a 401 is retried once with a fresh token', async () => {
  let calls = 0
  const fetch = fakeServer({
    'GET /api/v1/me': () => (++calls === 1 ? DENIED() : Response.json({ id: 1 })),
    'POST /api/v1/auth/refresh': TOKEN,
  })

  await expect(authFetch('/api/v1/me')).resolves.toEqual({ id: 1 })

  const retry = fetch.mock.calls[2][1]?.headers as Headers
  expect(retry.get('Authorization')).toBe('Bearer token-1')
})

test('when the refresh is refused too, the user is signed out', async () => {
  const listener = await signedInListener()
  fakeServer({ 'POST /api/v1/auth/refresh': DENIED, 'GET /api/v1/me': DENIED })

  await expect(authFetch('/api/v1/me')).rejects.toThrow('401')

  expect(listener).toHaveBeenCalledWith('signedOut')
})

test('with no sign-in cookie the server answers 204 and nobody is signed in', async () => {
  fakeServer({ 'POST /api/v1/auth/refresh': EMPTY })

  await expect(refresh()).resolves.toBe('rejected')
  await expect(authFetch('/api/v1/me')).rejects.toMatchObject({ status: 404 })
})

test('a sign out the server did not confirm is an error', async () => {
  fakeServer({ 'POST /api/v1/auth/signout': () => new Response(null, { status: 500 }) })

  await expect(signOut()).rejects.toThrow('500')
})

test('the access token is never put in browser storage', async () => {
  fakeServer({ 'POST /api/v1/auth/signin': TOKEN, 'POST /api/v1/auth/refresh': TOKEN })

  await signIn('asha@example.org', 'purple-kettle-runs-far', true)
  await refresh()

  expect(JSON.stringify({ ...localStorage, ...sessionStorage })).not.toContain('token-1')
  expect(document.cookie).not.toContain('token-1')
})

test('the token is renewed one minute before it runs out', async () => {
  vi.useFakeTimers()
  const fetch = fakeServer({ 'POST /api/v1/auth/refresh': TOKEN })
  await refresh()

  await vi.advanceTimersByTimeAsync(839_000)
  expect(fetch).toHaveBeenCalledTimes(1)

  await vi.advanceTimersByTimeAsync(1_000)
  expect(fetch).toHaveBeenCalledTimes(2)
})

test('a server that cannot be reached does not sign you out, and is tried again', async () => {
  vi.useFakeTimers()
  const listener = await signedInListener()
  const fetch = fakeServer({ 'POST /api/v1/auth/refresh': FAILED })

  await vi.advanceTimersByTimeAsync(840_000)
  expect(listener).not.toHaveBeenCalled()

  await vi.advanceTimersByTimeAsync(30_000)
  expect(fetch).toHaveBeenCalledTimes(2)
})

test('the refresh waits for the lock that all tabs share', async () => {
  let release = () => {}
  const otherTabDone = new Promise<void>((resolve) => (release = resolve))
  const request = vi.fn(async (_name: string, task: () => Promise<unknown>) => {
    await otherTabDone
    return task()
  })
  Object.defineProperty(navigator, 'locks', { value: { request }, configurable: true })
  const fetch = fakeServer({ 'POST /api/v1/auth/refresh': TOKEN })

  const result = refresh()
  expect(request).toHaveBeenCalledWith('dogworld-refresh', expect.any(Function))
  expect(fetch).not.toHaveBeenCalled()
  release()

  await expect(result).resolves.toBe('ok')
})

test('sign in sends the password once and tells other tabs, without any token', async () => {
  const fetch = fakeServer({ 'POST /api/v1/auth/signin': TOKEN })
  const otherTab = new BroadcastChannel('dogworld-auth')
  const heard = new Promise((resolve) => (otherTab.onmessage = (event) => resolve(event.data)))

  await signIn('asha@example.org', 'purple-kettle-runs-far', false)

  expect(await heard).toBe('signedIn')
  expect(sentBody(fetch, 'POST', '/api/v1/auth/signin').rememberMe).toBe(false)
  otherTab.close()
})

test('after sign out, later calls carry no token', async () => {
  await signedInListener()
  const fetch = fakeServer({
    'POST /api/v1/auth/signout': EMPTY,
    'GET /api/v1/me': DENIED,
    'POST /api/v1/auth/refresh': DENIED,
  })

  await signOut()
  await expect(authFetch('/api/v1/me')).rejects.toThrow('401')

  const headers = fetch.mock.calls[1][1]?.headers as Headers
  expect(headers.get('Authorization')).toBeNull()
})

test('sign out everywhere calls the server and signs this tab out', async () => {
  const listener = await signedInListener()
  const fetch = fakeServer({ 'POST /api/v1/auth/signout-all': EMPTY })

  await signOutAll()

  expect(fetch).toHaveBeenCalledWith('/api/v1/auth/signout-all', expect.anything())
  expect(listener).toHaveBeenCalledWith('signedOut')
})

test('a failed sign out everywhere is an error and keeps you signed in', async () => {
  const listener = await signedInListener()
  fakeServer({ 'POST /api/v1/auth/signout-all': FAILED })

  await expect(signOutAll()).rejects.toThrow('500')

  expect(listener).not.toHaveBeenCalled()
})
