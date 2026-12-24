import { screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { forget } from '../auth/session'
import { DENIED, FAILED, fakeServer, renderApp } from '../test-utils'

// Noon in Bengaluru (06:30 UTC) unless a test says otherwise. Only the clock is faked.
const at = (utc: string) => {
  vi.useFakeTimers({ toFake: ['Date'] })
  vi.setSystemTime(new Date(utc))
}
beforeEach(() => at('2026-12-24T06:30:00Z'))
afterEach(() => {
  forget()
  vi.useRealTimers()
})

const place = (slug: string, name: string, more: object = {}) => ({
  slug,
  name,
  area: null,
  address: null,
  latitude: null,
  longitude: null,
  phones: ['080 1234 5678'],
  whatsapp: null,
  website: null,
  is24x7: false,
  openNow: null,
  verified: true,
  verifiedAt: '2026-12-10T04:00:00Z',
  note: null,
  sourceUrl: null,
  ...more,
})

/** Opens the Emergency page as someone who is not signed in. */
function open(lists: { hospitals?: object[]; rescue?: object[]; helplines?: object[] }) {
  fakeServer({
    'POST /api/v1/auth/refresh': DENIED,
    'GET /api/v1/emergency': () =>
      Response.json({ city: 'Bengaluru', hospitals: [], rescue: [], helplines: [], ...lists }),
  })
  renderApp('/emergency')
}

const card = async (name: string) => (await screen.findByText(name)).closest('li')!

test('a number can be dialled with one tap', async () => {
  open({ hospitals: [place('a', 'City Hospital')] })

  const call = within(await card('City Hospital')).getByRole('link', { name: 'Call 080 1234 5678' })

  expect(call).toHaveAttribute('href', 'tel:08012345678')
})

test('only the first contact to try has the accent button', async () => {
  open({
    hospitals: [place('a', 'First Hospital'), place('b', 'Second Hospital')],
    helplines: [place('c', 'A Helpline')],
  })
  await screen.findByText('First Hospital')

  const accented = screen
    .getAllByRole('link', { name: /^Call/ })
    .filter((link) => link.className.includes('bg-accent'))

  expect(accented).toHaveLength(1)
  expect(await card('First Hospital')).toContainElement(accented[0])
})

test('with no hospitals, the first helpline is the one to try', async () => {
  open({ helplines: [place('c', 'A Helpline')] })

  expect(within(await card('A Helpline')).getByRole('link', { name: /^Call/ })).toHaveClass(
    'bg-accent',
  )
})

test.each([
  [{ is24x7: true, openNow: true }, 'Reported open 24 hours: call to confirm'],
  [{ openNow: true }, 'Listed as open now: call to confirm'],
])('hours nobody checked are only reported: %o', async (hours, words) => {
  open({
    hospitals: [place('a', 'City Hospital', { ...hours, verified: false, verifiedAt: null })],
  })

  expect(await card('City Hospital')).toHaveTextContent(words)
})

test.each([
  [{ is24x7: true, openNow: true }, 'Open 24 hours'],
  [{ openNow: true }, 'Open now'],
  [{ openNow: false }, 'Closed now'],
  [{ openNow: null }, 'Hours not known: call first'],
])('says whether it is open: %o', async (hours, words) => {
  open({ hospitals: [place('a', 'City Hospital', hours)] })

  expect(await card('City Hospital')).toHaveTextContent(words)
})

test('a checked contact shows when, and an unchecked one says so and names its source', async () => {
  open({
    hospitals: [place('a', 'Checked Hospital')],
    helplines: [
      place('b', 'Public Helpline', {
        verified: false,
        verifiedAt: null,
        sourceUrl: 'https://example.gov/help',
      }),
    ],
  })

  expect(await card('Checked Hospital')).toHaveTextContent('Checked by Dog World on 10 Dec 2026')
  const unchecked = await card('Public Helpline')
  expect(unchecked).toHaveTextContent('Not yet checked by Dog World: call to confirm')
  expect(
    within(unchecked).getByRole('link', { name: 'Where this number comes from' }),
  ).toHaveAttribute('href', 'https://example.gov/help')
})

test('directions and WhatsApp open with the right place and number', async () => {
  open({
    hospitals: [
      place('a', 'City Hospital', { latitude: 12.97, longitude: 77.59, whatsapp: '+91 98 000' }),
    ],
  })

  const found = within(await card('City Hospital'))

  expect(found.getByRole('link', { name: 'Directions to City Hospital' })).toHaveAttribute(
    'href',
    'https://www.google.com/maps/search/?api=1&query=12.97%2C77.59',
  )
  expect(found.getByRole('link', { name: 'WhatsApp City Hospital' })).toHaveAttribute(
    'href',
    'https://wa.me/9198000',
  )
})

test('an empty list says nothing is checked yet, and still says to call a vet', async () => {
  open({})

  expect(await screen.findAllByText('None we have checked yet for Bengaluru.')).toHaveLength(3)
  expect(screen.getByText(/call your nearest vet now/)).toBeInTheDocument()
})

test('when the list cannot be loaded, the page still says what to do', async () => {
  fakeServer({ 'POST /api/v1/auth/refresh': DENIED, 'GET /api/v1/emergency': FAILED })
  renderApp('/emergency')

  expect(await screen.findByRole('alert', {}, { timeout: 4000 })).toHaveTextContent(
    'Call your nearest vet now.',
  )
  expect(screen.getByText(/badly hurt/)).toBeInTheDocument()
})

test('at night the page starts with the hospitals that say they are open all night', async () => {
  at('2026-12-24T17:30:00Z') // 11 pm in Bengaluru
  open({
    hospitals: [
      place('day', 'Day Clinic'),
      place('night', 'Night Hospital', {
        is24x7: true,
        verified: false,
        phones: ['+91 80 1111 2222'],
      }),
    ],
  })

  const night = (await screen.findByRole('heading', { name: /It is night/ })).closest('section')!
  expect(within(night).getByRole('link', { name: /Night Hospital/ })).toHaveAttribute(
    'href',
    'tel:+918011112222',
  )
  expect(within(night).queryByText('Day Clinic')).not.toBeInTheDocument()
  expect(within(night).getByText('Not yet checked by Dog World.')).toBeInTheDocument()
})

test('in the day there is no night card', async () => {
  open({ hospitals: [place('night', 'Night Hospital', { is24x7: true })] })

  await screen.findAllByText('Night Hospital')
  expect(screen.queryByRole('heading', { name: /It is night/ })).not.toBeInTheDocument()
})
