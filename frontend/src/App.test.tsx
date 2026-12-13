import { fireEvent, screen } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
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

test('sign up needs both boxes ticked', async () => {
  const fetch = fakeServer({ ...signedOut, 'POST /api/v1/auth/signup': EMPTY })
  renderApp('/signup')
  await screen.findByRole('heading', { name: 'Create an account' })

  type('Email', 'asha@example.org')
  type('Your name', 'Asha')
  type('Password', 'purple-kettle-runs-far')
  fireEvent.click(screen.getByRole('button', { name: 'Create account' }))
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
