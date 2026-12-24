import { fireEvent, screen, within } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import { forget } from '../auth/session'
import { CONTENT } from '../test-data'
import { DENIED, fakeServer, renderApp, sentBody, SIGNED_IN } from '../test-utils'

afterEach(forget)

const signedOut = { ...CONTENT, 'POST /api/v1/auth/refresh': DENIED }

/** A server that keeps whatever list the app last stored. */
function savedServer(start: unknown[]) {
  let list = start
  return fakeServer({
    ...CONTENT,
    ...SIGNED_IN,
    'GET /api/v1/me/saved': () => Response.json(list),
    'PUT /api/v1/me/saved': (init) => {
      list = (JSON.parse(init!.body as string) as { items: unknown[] }).items
      return Response.json(list)
    },
  })
}

test('saving a first aid guide puts it at the top of the saved list with its title', async () => {
  const fetch = savedServer([{ type: 'BREED', slug: 'indie', title: 'Indie' }])
  renderApp('/first-aid/heatstroke')

  const save = await screen.findByRole('button', { name: 'Save' })
  await expect.poll(() => save.hasAttribute('disabled')).toBe(false)
  fireEvent.click(save)

  const done = await screen.findByRole('button', { name: 'Saved' })
  expect(done).toHaveAttribute('aria-pressed', 'true')
  expect(sentBody(fetch, 'PUT', '/api/v1/me/saved')).toEqual({
    items: [
      { type: 'FIRST_AID', slug: 'heatstroke', title: 'Heatstroke' },
      { type: 'BREED', slug: 'indie', title: 'Indie' },
    ],
  })
})

test('tapping Saved again takes the page off the list', async () => {
  const fetch = savedServer([
    { type: 'BREED', slug: 'indie', title: 'Indie' },
    { type: 'BREED', slug: 'labrador', title: 'Labrador' },
  ])
  renderApp('/breeds/indie')

  fireEvent.click(await screen.findByRole('button', { name: 'Saved' }))

  expect(await screen.findByRole('button', { name: 'Save' })).toHaveAttribute(
    'aria-pressed',
    'false',
  )
  expect(sentBody(fetch, 'PUT', '/api/v1/me/saved')).toEqual({
    items: [{ type: 'BREED', slug: 'labrador', title: 'Labrador' }],
  })
})

test('signed out, Save asks the person to sign in and stores nothing', async () => {
  const fetch = fakeServer(signedOut)
  renderApp('/directory/open-clinic')

  fireEvent.click(await screen.findByRole('button', { name: 'Save' }))

  const ask = screen.getByText('Sign in to save pages for later.')
  expect(within(ask).getByRole('link', { name: 'Sign in' })).toHaveAttribute('href', '/signin')
  expect(fetch).not.toHaveBeenCalledWith('/api/v1/me/saved', expect.anything())
})

test('My account lists saved pages with links, and a food opens the checker on that food', async () => {
  savedServer([
    { type: 'PLACE', slug: 'open-clinic', title: 'Open Clinic' },
    { type: 'FOOD', slug: 'grapes', title: 'Grapes and raisins' },
  ])
  renderApp('/account')

  const list = (await screen.findByRole('heading', { name: 'Saved' })).closest('section')!
  expect(await within(list).findByRole('link', { name: /Open Clinic/ })).toHaveAttribute(
    'href',
    '/directory/open-clinic',
  )
  const grapes = within(list).getByRole('link', { name: /Grapes and raisins/ })
  expect(grapes).toHaveAttribute('href', '/is-it-safe?q=Grapes%20and%20raisins')

  fireEvent.click(grapes)

  expect(await screen.findByRole('heading', { name: 'Grapes and raisins' })).toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'Saved' })).toBeInTheDocument()
})

test('removing a saved page from My account stores the shorter list', async () => {
  const fetch = savedServer([
    { type: 'PLACE', slug: 'open-clinic', title: 'Open Clinic' },
    { type: 'FOOD', slug: 'grapes', title: 'Grapes' },
  ])
  renderApp('/account')

  fireEvent.click(await screen.findByRole('button', { name: 'Remove Open Clinic from saved' }))

  await expect.poll(() => screen.queryByRole('link', { name: /Open Clinic/ })).toBeNull()
  expect(sentBody(fetch, 'PUT', '/api/v1/me/saved')).toEqual({
    items: [{ type: 'FOOD', slug: 'grapes', title: 'Grapes' }],
  })
})

test('My account says how to save when nothing is saved', async () => {
  savedServer([])
  renderApp('/account')

  expect(await screen.findByText(/Nothing saved yet/)).toBeInTheDocument()
})
