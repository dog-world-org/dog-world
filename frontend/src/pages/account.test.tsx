import { fireEvent, screen, waitFor, within } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import { forget } from '../auth/session'
import {
  DENIED,
  EMPTY,
  fakeServer,
  renderApp,
  sentBody,
  SIGNED_IN,
  type,
  USER,
} from '../test-utils'

afterEach(forget)

const device = (id: string, userAgent: string, current: boolean) => ({
  id,
  userAgent,
  ip: '203.0.113.0',
  createdAt: '2026-12-01T04:00:00Z',
  lastUsedAt: '2026-12-13T10:00:00Z',
  current,
})
const PHONE = device('phone-1', 'Chrome/140.0 Android', false)
const LAPTOP = device('laptop-1', 'Firefox/140.0 Linux', true)

const row = async (name: RegExp) => (await screen.findByText(name)).closest('li')!

test('the devices list shows each sign-in in Indian time and marks this one', async () => {
  fakeServer({ ...SIGNED_IN, 'GET /api/v1/me/sessions': () => Response.json([LAPTOP, PHONE]) })
  renderApp('/account')

  const laptop = await row(/Firefox, Linux/)

  expect(laptop).toHaveTextContent('(this device)')
  // 10:00 UTC is 3:30 pm in India.
  expect(laptop).toHaveTextContent(/last active 13 Dec 2026, 3:30\spm/)
  expect(await row(/Chrome, Android/)).not.toHaveTextContent('(this device)')
})

test('signing out another device ends only that one', async () => {
  let devices = [LAPTOP, PHONE]
  const fetch = fakeServer({
    ...SIGNED_IN,
    'GET /api/v1/me/sessions': () => Response.json(devices),
    'DELETE /api/v1/me/sessions/phone-1': () => {
      devices = [LAPTOP]
      return EMPTY()
    },
  })
  renderApp('/account')

  fireEvent.click(within(await row(/Chrome, Android/)).getByRole('button', { name: 'Sign out' }))

  await expect.poll(() => screen.queryByText(/Chrome, Android/)).toBeNull()
  expect(screen.getByRole('heading', { name: 'My account' })).toBeInTheDocument()
  expect(fetch).not.toHaveBeenCalledWith('/api/v1/auth/signout', expect.anything())
})

test('signing out this device from the list signs you out', async () => {
  fakeServer({
    ...SIGNED_IN,
    'GET /api/v1/me/sessions': () => Response.json([LAPTOP]),
    'POST /api/v1/auth/signout': EMPTY,
  })
  renderApp('/account')

  fireEvent.click(within(await row(/Firefox, Linux/)).getByRole('button', { name: 'Sign out' }))

  expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
})

test('Sign out everywhere signs you out', async () => {
  const fetch = fakeServer({ ...SIGNED_IN, 'POST /api/v1/auth/signout-all': EMPTY })
  renderApp('/account')

  fireEvent.click(await screen.findByRole('button', { name: 'Sign out everywhere' }))

  expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
  expect(fetch).toHaveBeenCalledWith('/api/v1/auth/signout-all', expect.anything())
})

test('a password change sends both passwords and empties the boxes', async () => {
  const fetch = fakeServer({ ...SIGNED_IN, 'POST /api/v1/me/password': EMPTY })
  renderApp('/account')
  await screen.findByRole('heading', { name: 'My account' })

  type('Current password', 'old-purple-kettle')
  type('New password', 'new-purple-kettle')
  fireEvent.click(screen.getByRole('button', { name: 'Change password' }))

  expect(await screen.findByText(/Password changed/)).toBeInTheDocument()
  expect(sentBody(fetch, 'POST', '/api/v1/me/password')).toEqual({
    currentPassword: 'old-purple-kettle',
    newPassword: 'new-purple-kettle',
  })
  expect(screen.getByLabelText('Current password')).toHaveValue('')
  expect(screen.getByLabelText('New password')).toHaveValue('')
})

test('a wrong current password is explained and the boxes keep their text', async () => {
  fakeServer({
    ...SIGNED_IN,
    'POST /api/v1/me/password': () =>
      Response.json({ code: 'password.wrong_current' }, { status: 400 }),
  })
  renderApp('/account')
  await screen.findByRole('heading', { name: 'My account' })

  type('Current password', 'not-my-password')
  type('New password', 'new-purple-kettle')
  fireEvent.click(screen.getByRole('button', { name: 'Change password' }))

  expect(await screen.findByRole('alert')).toHaveTextContent('The current password is wrong.')
  expect(screen.getByLabelText('New password')).toHaveValue('new-purple-kettle')
})

test('saving a new name sends it', async () => {
  let name = 'Asha'
  const fetch = fakeServer({
    ...SIGNED_IN,
    'GET /api/v1/me': () => Response.json({ ...USER, displayName: name }),
    'PUT /api/v1/me': () => {
      name = 'Asha R'
      return EMPTY()
    },
  })
  renderApp('/account')
  await screen.findByRole('heading', { name: 'My account' })

  type('Your name', 'Asha R')
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))

  expect(await screen.findByText('Saved.')).toBeInTheDocument()
  // The name is read back from the server, so the rest of the app shows the new one.
  await expect
    .poll(
      () =>
        fetch.mock.calls.filter(([path, init]) => path === '/api/v1/me' && init?.method === 'GET')
          .length,
    )
    .toBe(2)
  expect(sentBody(fetch, 'PUT', '/api/v1/me')).toEqual({ displayName: 'Asha R' })
})

test('an unverified person can ask for the link again', async () => {
  const fetch = fakeServer({
    ...SIGNED_IN,
    'GET /api/v1/me': () => Response.json({ ...USER, emailVerified: false }),
    'POST /api/v1/me/resend-verification': EMPTY,
  })
  renderApp('/account')

  fireEvent.click(await screen.findByRole('button', { name: 'Send the verification link again' }))

  expect(await screen.findByText('Sent. Please check your email.')).toBeInTheDocument()
  expect(sentBody(fetch, 'POST', '/api/v1/me/resend-verification')).toEqual({})
})

test('the verify page uses the link only when the button is pressed', async () => {
  const fetch = fakeServer({
    'POST /api/v1/auth/refresh': DENIED,
    'POST /api/v1/auth/verify-email': EMPTY,
  })
  renderApp('/verify-email#token=mail-token')
  const button = await screen.findByRole('button', { name: 'Verify my email' })
  await waitFor(() => expect(button).toBeEnabled())
  // Email scanners open links. Opening the page must not use the link up.
  expect(sentBody(fetch, 'POST', '/api/v1/auth/verify-email')).toBeUndefined()

  fireEvent.click(button)

  expect(await screen.findByText('Your email is verified.')).toBeInTheDocument()
  expect(sentBody(fetch, 'POST', '/api/v1/auth/verify-email')).toEqual({ token: 'mail-token' })
})

test('a reset link sets the new password with the token from the link', async () => {
  const fetch = fakeServer({
    'POST /api/v1/auth/refresh': DENIED,
    'POST /api/v1/auth/reset': EMPTY,
  })
  renderApp('/reset#token=mail-token')
  await screen.findByRole('heading', { name: 'Choose a new password' })

  type('New password', 'new-purple-kettle')
  fireEvent.click(screen.getByRole('button', { name: 'Save new password' }))

  expect(await screen.findByText(/every device is signed out/)).toBeInTheDocument()
  expect(sentBody(fetch, 'POST', '/api/v1/auth/reset')).toEqual({
    token: 'mail-token',
    password: 'new-purple-kettle',
  })
})

test('a used or old reset link is explained', async () => {
  fakeServer({
    'POST /api/v1/auth/refresh': DENIED,
    'POST /api/v1/auth/reset': () => Response.json({ code: 'link.invalid' }, { status: 400 }),
  })
  renderApp('/reset#token=old-token')
  await screen.findByRole('heading', { name: 'Choose a new password' })

  type('New password', 'new-purple-kettle')
  fireEvent.click(screen.getByRole('button', { name: 'Save new password' }))

  expect(await screen.findByRole('alert')).toHaveTextContent('wrong, already used or too old')
})

test('asking for a reset link sends the email and does not say if it exists', async () => {
  const fetch = fakeServer({
    'POST /api/v1/auth/refresh': DENIED,
    'POST /api/v1/auth/reset-request': EMPTY,
  })
  renderApp('/reset')
  await screen.findByRole('heading', { name: 'Reset your password' })

  type('Email', 'asha@example.org')
  fireEvent.click(screen.getByRole('button', { name: 'Send reset link' }))

  expect(await screen.findByText(/If there is an account for this email/)).toBeInTheDocument()
  expect(sentBody(fetch, 'POST', '/api/v1/auth/reset-request')).toEqual({
    email: 'asha@example.org',
  })
})

test('after a password change the devices list is read again', async () => {
  let devices = [LAPTOP, PHONE]
  fakeServer({
    ...SIGNED_IN,
    'GET /api/v1/me/sessions': () => Response.json(devices),
    'POST /api/v1/me/password': () => {
      devices = [LAPTOP]
      return EMPTY()
    },
  })
  renderApp('/account')
  await row(/Chrome, Android/)

  type('Current password', 'old-purple-kettle')
  type('New password', 'new-purple-kettle')
  fireEvent.click(screen.getByRole('button', { name: 'Change password' }))

  await expect.poll(() => screen.queryByText(/Chrome, Android/)).toBeNull()
})

test('verifying while signed in removes the "not verified" notice', async () => {
  let emailVerified = false
  fakeServer({
    ...SIGNED_IN,
    'GET /api/v1/me': () => Response.json({ ...USER, emailVerified }),
    'POST /api/v1/auth/verify-email': () => {
      emailVerified = true
      return EMPTY()
    },
  })
  renderApp('/verify-email#token=mail-token')
  const button = await screen.findByRole('button', { name: 'Verify my email' })
  await waitFor(() => expect(button).toBeEnabled())
  fireEvent.click(button)
  await screen.findByText('Your email is verified.')

  fireEvent.click(screen.getAllByRole('link', { name: 'My account' })[0])

  await screen.findByRole('heading', { name: 'My account' })
  expect(screen.queryByText('Your email is not verified yet.')).not.toBeInTheDocument()
})

test('a password is hidden until you ask to see it', async () => {
  fakeServer({ 'POST /api/v1/auth/refresh': DENIED })
  renderApp('/signin')
  const password = await screen.findByLabelText('Password')
  expect(password).toHaveAttribute('type', 'password')

  fireEvent.click(screen.getByRole('button', { name: 'Show' }))
  expect(password).toHaveAttribute('type', 'text')

  fireEvent.click(screen.getByRole('button', { name: 'Hide' }))
  expect(password).toHaveAttribute('type', 'password')
})
