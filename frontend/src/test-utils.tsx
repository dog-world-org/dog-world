import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { vi } from 'vitest'
import App from './App'
import AuthProvider from './auth/AuthProvider'

export const USER = {
  id: 1,
  email: 'asha@example.org',
  displayName: 'Asha',
  role: 'USER',
  emailVerified: true,
}

export const TOKEN = () => Response.json({ accessToken: 'token-1', expiresInSeconds: 900 })
export const DENIED = () => Response.json({ code: 'signin.again' }, { status: 401 })
export const EMPTY = () => new Response(null, { status: 204 })
export const FAILED = () => new Response(null, { status: 500 })

/** The server as a signed-in person sees it. */
export const SIGNED_IN = {
  'POST /api/v1/auth/refresh': TOKEN,
  'GET /api/v1/me': () => Response.json(USER),
  'GET /api/v1/me/sessions': () => Response.json([]),
  'GET /api/v1/me/saved': () => Response.json([]),
}

export const type = (label: string, value: string) =>
  fireEvent.change(screen.getByLabelText(label), { target: { value } })

/** The body the app sent to "METHOD /path", or undefined if it never called it. */
export function sentBody(fetch: ReturnType<typeof fakeServer>, method: string, path: string) {
  const call = fetch.mock.calls.find(
    ([url, init]) => url === path && (init?.method ?? 'GET') === method,
  )
  return call && JSON.parse((call[1]?.body as string | undefined) ?? '{}')
}

/** Replaces fetch. Each key is "METHOD /path"; anything not listed answers 404. */
export function fakeServer(routes: Record<string, (init?: RequestInit) => Response>) {
  const fetch = vi.fn(async (path: string, init?: RequestInit) => {
    const route = routes[`${init?.method ?? 'GET'} ${path}`]
    return route ? route(init) : new Response(null, { status: 404 })
  })
  vi.stubGlobal('fetch', fetch)
  return fetch
}

export function renderApp(path: string) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <MemoryRouter initialEntries={[path]}>
          <App />
        </MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>,
  )
}
