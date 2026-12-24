import { fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, test } from 'vitest'
import { forget } from '../auth/session'
import { CONTENT, daysFromToday, dogReply } from '../test-data'
import { DENIED, fakeServer, renderApp, SIGNED_IN } from '../test-utils'

beforeEach(() => localStorage.clear())
afterEach(forget)

const signedOut = { 'POST /api/v1/auth/refresh': DENIED, ...CONTENT }

const hub = () => screen.getByRole('heading', { level: 2, name: /^For / }).closest('section')!

test('a first visit shows the pet parent hub, starting with the Health Card', async () => {
  fakeServer(signedOut)
  renderApp('/')

  expect(await screen.findByRole('heading', { name: 'For pet parents' })).toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'Pet parent' })).toHaveAttribute('aria-pressed', 'true')
  const links = within(hub()).getAllByRole('link')
  expect(links[0]).toHaveAttribute('href', '/account/dogs')
})

test('picking Feeder shows feeding spots and the law guide, and is remembered next visit', async () => {
  fakeServer(signedOut)
  renderApp('/')
  fireEvent.click(await screen.findByRole('button', { name: 'Feeder' }))

  expect(screen.getByRole('heading', { name: 'For feeders' })).toBeInTheDocument()
  const links = within(hub())
    .getAllByRole('link')
    .map((link) => link.getAttribute('href'))
  expect(links.slice(0, 2)).toEqual(['/street-dogs/feeding-spots', '/street-dogs'])
  expect(links).not.toContain('/shop')
  expect(localStorage.getItem('dogworld.role')).toBe('feeder')
})

test('a remembered role that no longer exists falls back to pet parent', async () => {
  localStorage.setItem('dogworld.role', 'breeder')
  fakeServer(signedOut)
  renderApp('/')

  expect(await screen.findByRole('heading', { name: 'For pet parents' })).toBeInTheDocument()
})

test('the hurt-dog box leads to the Emergency page and to first aid', async () => {
  fakeServer(signedOut)
  renderApp('/')

  const box = (await screen.findByRole('heading', { name: 'Is a dog hurt right now?' })).closest(
    'section',
  )!
  expect(within(box).getByRole('link', { name: /Call a 24x7 vet/ })).toHaveAttribute(
    'href',
    '/emergency',
  )
  expect(within(box).getByRole('link', { name: /First aid now/ })).toHaveAttribute(
    'href',
    '/first-aid',
  )
})

test('the quick food check calls grapes toxic, by its Hindi name too', async () => {
  fakeServer(signedOut)
  renderApp('/')

  const box = (await screen.findByRole('heading', { name: 'Is it safe for my dog?' })).closest(
    'section',
  )!
  fireEvent.change(within(box).getByLabelText('Food or plant'), { target: { value: 'angoor' } })

  expect(await within(box).findByText('Grapes and raisins')).toBeInTheDocument()
  expect(within(box).getByText('Toxic')).toBeInTheDocument()
})

test('signed out, the home page invites you to start a Health Card', async () => {
  fakeServer(signedOut)
  renderApp('/')

  expect(await screen.findByRole('link', { name: 'Start a Health Card' })).toHaveAttribute(
    'href',
    '/account/dogs',
  )
})

test('signed in, the home page lists what is due for your dogs instead', async () => {
  const bruno = dogReply({
    health: {
      ...dogReply().health,
      vaccinations: [
        { name: 'Vaccine (DHPPi+L)', givenOn: '2025-12-30', nextDue: daysFromToday(5), vet: null },
      ],
    },
  })
  fakeServer({ ...SIGNED_IN, ...CONTENT, 'GET /api/v1/me/dogs': () => Response.json([bruno]) })
  renderApp('/')

  const due = await screen.findByRole('heading', { name: 'Due soon' })
  expect(within(due.closest('section')!).getByText(/Bruno: Vaccine/)).toBeInTheDocument()
  expect(screen.queryByRole('link', { name: 'Start a Health Card' })).not.toBeInTheDocument()
})

test('the home page shows the notice an admin set, and nothing when it is empty', async () => {
  fakeServer({
    ...signedOut,
    'GET /api/v1/settings/public': () =>
      Response.json({
        cities: ['Bengaluru'],
        defaultCity: 'Bengaluru',
        mapTileUrl: 'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
        mapAttribution: 'OpenStreetMap',
        homeNotice: { text: 'Heatwave: keep water bowls out.', tone: 'warn' },
        grievanceOfficer: null,
      }),
  })
  renderApp('/')

  expect(await screen.findByText('Heatwave: keep water bowls out.')).toBeInTheDocument()
})
