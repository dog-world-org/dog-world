import { screen, within } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import { forget } from '../auth/session'
import { DENIED, FAILED, fakeServer, renderApp } from '../test-utils'

afterEach(forget)

const provider = (slug: string, name: string, more: object = {}) => ({
  slug,
  type: 'HOME_VET',
  name,
  area: null,
  address: null,
  phones: [],
  whatsapp: null,
  email: null,
  website: null,
  note: null,
  priceNote: null,
  serviceAreas: [],
  practiceArea: null,
  enrolmentNo: null,
  verified: false,
  verifiedAt: null,
  sourceUrl: 'https://example.org/source',
  sourceDate: '2026-12-15',
  primary: false,
  ...more,
})

function open(path: string, kind: string, providers: object[]) {
  fakeServer({
    'POST /api/v1/auth/refresh': DENIED,
    [`GET /api/v1/providers/${kind}`]: () => Response.json({ city: 'Bengaluru', providers }),
  })
  renderApp(path)
}

test('the home vet page warns about credentials and asks to see the vet registration', async () => {
  open('/home-vet', 'home-vet', [])

  expect(
    await screen.findByText(/Dog World does not vouch for these providers/),
  ).toBeInTheDocument()
  expect(
    screen.getByText(/Ask to see the vet's registration with the Veterinary Council/),
  ).toBeInTheDocument()
})

test('the grooming page has the vouching warning but not the vet registration line', async () => {
  open('/grooming', 'grooming', [provider('g', 'Groomer')])

  expect(
    await screen.findByText(/Dog World does not vouch for these providers/),
  ).toBeInTheDocument()
  expect(screen.queryByText(/registration with the Veterinary Council/)).not.toBeInTheDocument()
})

test('a provider shows its dated price note, areas, WhatsApp link and not-yet-checked label', async () => {
  open('/home-vet', 'home-vet', [
    provider('v', 'Vetic', {
      priceNote: 'Home visit ₹399. As listed on their site on 15 Dec 2026.',
      serviceAreas: ['HSR Layout', 'Koramangala'],
      whatsapp: '+91 93540 74426',
    }),
  ])

  const card = (await screen.findByText('Vetic')).closest('li')!

  expect(within(card).getByText(/As listed on their site on 15 Dec 2026/)).toBeInTheDocument()
  expect(within(card).getByText(/HSR Layout, Koramangala/)).toBeInTheDocument()
  expect(within(card).getByRole('link', { name: 'WhatsApp' })).toHaveAttribute(
    'href',
    'https://wa.me/919354074426',
  )
  expect(within(card).getByText(/Not yet checked by Dog World/)).toBeInTheDocument()
})

test('no provider gets the accent colour because nobody is ranked first', async () => {
  open('/home-vet', 'home-vet', [
    provider('a', 'A', { phones: ['9217900171'] }),
    provider('b', 'B', { phones: ['9000000000'] }),
  ])

  await screen.findByText('A')

  for (const link of screen.getAllByRole('link', { name: /^Call/ }))
    expect(link).not.toHaveClass('bg-accent')
})

test('an empty list says nothing is listed yet for the city', async () => {
  open('/grooming', 'grooming', [])

  expect(await screen.findByText('None listed yet for Bengaluru.')).toBeInTheDocument()
})

test('when the server fails the page says so', async () => {
  fakeServer({ 'POST /api/v1/auth/refresh': DENIED, 'GET /api/v1/providers/grooming': FAILED })
  renderApp('/grooming')

  expect(await screen.findByRole('alert', {}, { timeout: 4000 })).toHaveTextContent(
    'could not be loaded',
  )
})
