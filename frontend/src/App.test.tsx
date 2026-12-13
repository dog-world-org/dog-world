import { fireEvent, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import { forget } from './auth/session'
import {
  DENIED,
  EMPTY,
  FAILED,
  fakeServer,
  renderApp,
  sentBody,
  SIGNED_IN,
  TOKEN,
  type,
  USER,
} from './test-utils'

afterEach(forget)

const signedOut = { 'POST /api/v1/auth/refresh': DENIED }

/** A request would be sent a moment after the click, so wait before saying none was. */
const aMoment = () => new Promise((resolve) => setTimeout(resolve, 50))

test('the header has the name, Emergency and Sign in', async () => {
  fakeServer(signedOut)
  renderApp('/emergency')

  expect(await screen.findByRole('link', { name: 'Sign in' })).toHaveAttribute('href', '/signin')
  expect(screen.getByRole('link', { name: 'Emergency' })).toHaveAttribute('href', '/emergency')
  expect(screen.getByText(/call your nearest vet now/)).toBeInTheDocument()
})

test('a reload signs in again from the refresh cookie', async () => {
  fakeServer(SIGNED_IN)
  renderApp('/account')

  expect(await screen.findByRole('heading', { name: 'My account' })).toBeInTheDocument()
  expect(screen.getAllByRole('button', { name: 'Sign out' })).not.toHaveLength(0)
  expect(screen.queryByRole('link', { name: 'Admin' })).not.toBeInTheDocument()
})

test('Sign out ends the session and shows Sign in again', async () => {
  const fetch = fakeServer({ ...SIGNED_IN, 'POST /api/v1/auth/signout': EMPTY })
  renderApp('/account')

  fireEvent.click(await screen.findByRole('button', { name: 'Sign out' }))

  expect(await screen.findByRole('link', { name: 'Sign in' })).toBeInTheDocument()
  // The account page is for signed-in people, so it gives way to the sign-in page.
  expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
  expect(fetch).toHaveBeenCalledWith('/api/v1/auth/signout', { method: 'POST' })
})

test.each([false, true])('sign in sends remember me = %s', async (remember) => {
  const fetch = fakeServer({
    ...signedOut,
    'GET /api/v1/me': () => Response.json(USER),
    'GET /api/v1/me/sessions': () => Response.json([]),
    'POST /api/v1/auth/signin': TOKEN,
  })
  // A protected page sends you to sign in, and back afterwards.
  renderApp('/account')
  await screen.findByRole('heading', { name: 'Sign in' })
  expect(screen.getByLabelText('Remember me')).not.toBeChecked()

  type('Email', 'asha@example.org')
  type('Password', 'purple-kettle-runs-far')
  if (remember) fireEvent.click(screen.getByLabelText('Remember me'))
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

  expect(await screen.findByRole('heading', { name: 'My account' })).toBeInTheDocument()
  expect(sentBody(fetch, 'POST', '/api/v1/auth/signin')).toEqual({
    email: 'asha@example.org',
    password: 'purple-kettle-runs-far',
    rememberMe: remember,
  })
})

test('a wrong password shows a message that does not say which part was wrong', async () => {
  fakeServer({
    ...signedOut,
    'POST /api/v1/auth/signin': () => Response.json({ code: 'signin.failed' }, { status: 401 }),
  })
  renderApp('/signin')
  await screen.findByRole('heading', { name: 'Sign in' })

  type('Email', 'asha@example.org')
  type('Password', 'not-the-password')
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

  expect(await screen.findByRole('alert')).toHaveTextContent('Email or password is wrong.')
})

test.each(['I am 18 or older.', /privacy notice/])(
  'sign up is not sent without "%s"',
  async (box) => {
    const fetch = fakeServer({ ...signedOut, 'POST /api/v1/auth/signup': EMPTY })
    renderApp('/signup')
    await screen.findByRole('heading', { name: 'Create an account' })
    type('Email', 'asha@example.org')
    type('Your name', 'Asha')
    type('Password', 'purple-kettle-runs-far')
    fireEvent.click(screen.getByLabelText('I am 18 or older.'))
    fireEvent.click(screen.getByLabelText(/privacy notice/))

    fireEvent.click(screen.getByLabelText(box))
    fireEvent.click(screen.getByRole('button', { name: 'Create account' }))

    await aMoment()
    expect(sentBody(fetch, 'POST', '/api/v1/auth/signup')).toBeUndefined()
  },
)

test('sign up needs both boxes ticked', async () => {
  const fetch = fakeServer({ ...signedOut, 'POST /api/v1/auth/signup': EMPTY })
  renderApp('/signup')
  await screen.findByRole('heading', { name: 'Create an account' })

  type('Email', 'asha@example.org')
  type('Your name', 'Asha')
  type('Password', 'purple-kettle-runs-far')
  fireEvent.click(screen.getByRole('button', { name: 'Create account' }))
  await aMoment()
  expect(fetch).not.toHaveBeenCalledWith('/api/v1/auth/signup', expect.anything())

  fireEvent.click(screen.getByLabelText('I am 18 or older.'))
  fireEvent.click(screen.getByLabelText(/privacy notice/))
  fireEvent.click(screen.getByRole('button', { name: 'Create account' }))

  expect(await screen.findByRole('heading', { name: 'Check your email' })).toBeInTheDocument()
  expect(sentBody(fetch, 'POST', '/api/v1/auth/signup')).toEqual({
    email: 'asha@example.org',
    displayName: 'Asha',
    password: 'purple-kettle-runs-far',
    adult: true,
    privacyAccepted: true,
  })
})

test('when sign out fails, a message shows and you stay signed in', async () => {
  fakeServer({ ...SIGNED_IN, 'POST /api/v1/auth/signout': FAILED })
  renderApp('/account')

  fireEvent.click((await screen.findAllByRole('button', { name: 'Sign out' }))[0])

  expect(await screen.findByRole('alert')).toHaveTextContent('Could not sign out.')
  expect(screen.getByRole('heading', { name: 'My account' })).toBeInTheDocument()
  expect(screen.queryByRole('link', { name: 'Sign in' })).not.toBeInTheDocument()
})

test.each(['OWNER', 'ADMIN'])('%s sees the Admin link and page', async (role) => {
  fakeServer({ ...SIGNED_IN, 'GET /api/v1/me': () => Response.json({ ...USER, role }) })
  renderApp('/admin')

  expect(await screen.findByRole('heading', { name: 'Admin' })).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Admin' })).toHaveAttribute('href', '/admin')
})

test('a normal user who opens /admin is sent to the home page', async () => {
  fakeServer(SIGNED_IN)
  renderApp('/admin')

  expect(await screen.findByRole('heading', { name: 'Help for every dog' })).toBeInTheDocument()
  expect(screen.queryByRole('heading', { name: 'Admin' })).not.toBeInTheDocument()
})

test('signing out in another tab signs this tab out too', async () => {
  fakeServer(SIGNED_IN)
  renderApp('/account')
  await screen.findByRole('heading', { name: 'My account' })

  const otherTab = new BroadcastChannel('dogworld-auth')
  otherTab.postMessage('signedOut')

  expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Sign in' })).toBeInTheDocument()
  otherTab.close()
})

test('while the session is being restored, a protected page waits instead of asking to sign in', async () => {
  let answer: (response: Response) => void = () => {}
  vi.stubGlobal(
    'fetch',
    vi.fn(() => new Promise<Response>((resolve) => (answer = resolve))),
  )
  renderApp('/account')

  expect(await screen.findByRole('status')).toHaveTextContent('Loading')
  expect(screen.queryByRole('heading', { name: 'Sign in' })).not.toBeInTheDocument()

  // The refresh is shared by the whole app, so it must not be left waiting for the next test.
  answer(DENIED())
  expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
})

test('after signing in you go back to the page you asked for', async () => {
  fakeServer({
    ...signedOut,
    'GET /api/v1/me': () => Response.json({ ...USER, role: 'ADMIN' }),
    'POST /api/v1/auth/signin': TOKEN,
  })
  renderApp('/admin')
  await screen.findByRole('heading', { name: 'Sign in' })

  type('Email', 'asha@example.org')
  type('Password', 'purple-kettle-runs-far')
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

  expect(await screen.findByRole('heading', { name: 'Admin' })).toBeInTheDocument()
})

test("the next person does not see the last person's devices", async () => {
  const device = {
    id: 'a',
    userAgent: 'Firefox/140.0 Linux',
    ip: '203.0.113.x',
    createdAt: '2026-12-01T04:00:00Z',
    lastUsedAt: '2026-12-13T10:00:00Z',
    current: true,
  }
  fakeServer({ ...SIGNED_IN, 'GET /api/v1/me/sessions': () => Response.json([device]) })
  renderApp('/account')
  await screen.findByText(/Firefox, Linux/)

  // Someone else signs in, and their list of devices has not arrived yet.
  fakeServer({ ...SIGNED_IN, 'POST /api/v1/auth/signout': EMPTY })
  vi.mocked(fetch).mockImplementation(async (path) => {
    if (path === '/api/v1/me/sessions') return new Promise<Response>(() => {})
    if (path === '/api/v1/me') return Response.json({ ...USER, id: 2 })
    if (path === '/api/v1/auth/signout') return EMPTY()
    return TOKEN()
  })
  fireEvent.click(screen.getAllByRole('button', { name: 'Sign out' })[0])
  await screen.findByRole('heading', { name: 'Sign in' })
  type('Email', 'ravi@example.org')
  type('Password', 'purple-kettle-runs-far')
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

  await screen.findByRole('heading', { name: 'My account' })
  expect(screen.queryByText(/Firefox, Linux/)).not.toBeInTheDocument()
})

test('when another tab signs in as someone else, nothing of the last person stays', async () => {
  const device = {
    id: 'a',
    userAgent: 'Firefox/140.0 Linux',
    ip: '203.0.113.x',
    createdAt: '2026-12-01T04:00:00Z',
    lastUsedAt: '2026-12-13T10:00:00Z',
    current: true,
  }
  fakeServer({ ...SIGNED_IN, 'GET /api/v1/me/sessions': () => Response.json([device]) })
  renderApp('/account')
  await screen.findByText(/Firefox, Linux/)

  // Ravi signs in in another tab. Their list of devices has not arrived yet.
  const ravi = { ...USER, id: 2, email: 'ravi@example.org', displayName: 'Ravi' }
  vi.stubGlobal(
    'fetch',
    vi.fn(async (path: string) => {
      if (path === '/api/v1/me') return Response.json(ravi)
      if (path === '/api/v1/me/sessions') return new Promise<Response>(() => {})
      return TOKEN()
    }),
  )
  const otherTab = new BroadcastChannel('dogworld-auth')
  otherTab.postMessage('signedIn')

  expect(await screen.findByText('ravi@example.org')).toBeInTheDocument()
  expect(screen.getByLabelText('Your name')).toHaveValue('Ravi')
  expect(screen.queryByText(/Firefox, Linux/)).not.toBeInTheDocument()
  otherTab.close()
})
