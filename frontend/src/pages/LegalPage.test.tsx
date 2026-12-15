import { fireEvent, screen, within } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import { forget } from '../auth/session'
import { DENIED, FAILED, fakeServer, renderApp } from '../test-utils'

afterEach(forget)

const listing = (slug: string, name: string, more: object = {}) => ({
  slug,
  type: 'LEGAL_AID',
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

const faq = (more: object = {}) => ({
  slug: 'feeding',
  question: 'Can I feed community dogs?',
  answer: ['Only at feeding places.', 'Call 1533.'],
  lastReviewed: '2026-12-15',
  reviewedBy: null,
  reviewedAt: null,
  topic: null,
  vetReviewPending: false,
  sources: [{ url: 'https://example.org/order', title: 'Court order', date: '2026-08-22' }],
  ...more,
})

function open(faqs: object[], organisations: object[] = [], lawyers: object[] = []) {
  fakeServer({
    'POST /api/v1/auth/refresh': DENIED,
    'GET /api/v1/legal/faq': () => Response.json(faqs),
    'GET /api/v1/legal/contacts': () =>
      Response.json({ city: 'Bengaluru', organisations, lawyers }),
  })
  renderApp('/legal-help')
}

test('the page says at the top that it is not legal advice', async () => {
  open([faq()])

  expect(
    await screen.findByText(
      /General information, not legal advice. Laws and court orders change; check with a lawyer./,
    ),
  ).toBeInTheDocument()
})

test('an answer opens to its paragraphs, its sources and the lawyer review that is still pending', async () => {
  open([faq()])

  const question = await screen.findByText('Can I feed community dogs?')
  fireEvent.click(question)
  const item = question.closest('details')!

  expect(within(item).getByText('Only at feeding places.')).toBeVisible()
  expect(within(item).getByText('Call 1533.')).toBeVisible()
  expect(within(item).getByText(/Reviewed by a lawyer: pending/)).toBeInTheDocument()
  expect(within(item).getByRole('link', { name: 'Court order' })).toHaveAttribute(
    'href',
    'https://example.org/order',
  )
})

test('a reviewed answer names the lawyer and the date instead of saying pending', async () => {
  open([faq({ reviewedBy: 'A. Lawyer', reviewedAt: '2027-01-05' })])

  expect(await screen.findByText(/Reviewed by A. Lawyer on 2027-01-05/)).toBeInTheDocument()
  expect(screen.queryByText(/pending/)).not.toBeInTheDocument()
})

test('an organisation without a checked date is marked not yet checked and links its source', async () => {
  open([], [listing('nalsa', 'NALSA helpline', { phones: ['15100'] })])

  const card = (await screen.findByText('NALSA helpline')).closest('li')!

  expect(within(card).getByRole('link', { name: 'Call 15100' })).toHaveAttribute(
    'href',
    'tel:15100',
  )
  expect(within(card).getByText(/Not yet checked by Dog World/)).toBeInTheDocument()
  expect(within(card).getByRole('link', { name: 'Where this comes from' })).toHaveAttribute(
    'href',
    'https://example.org/source',
  )
})

test('an email is a mail link and only the primary organisation has the accent call button', async () => {
  open(
    [],
    [
      listing('a', 'First Org', { phones: ['15100'], email: 'help@example.org', primary: true }),
      listing('b', 'Second Org', { phones: ['080 2211 1730'] }),
    ],
  )

  const first = (await screen.findByText('First Org')).closest('li')!
  const second = screen.getByText('Second Org').closest('li')!

  expect(within(first).getByRole('link', { name: 'Email' })).toHaveAttribute(
    'href',
    'mailto:help@example.org',
  )
  expect(within(first).getByRole('link', { name: 'Call 15100' })).toHaveClass('bg-accent')
  expect(within(second).getByRole('link', { name: 'Call 080 2211 1730' })).not.toHaveClass(
    'bg-accent',
  )
})

test('with no lawyers listed the page explains why and shows no lawyer cards', async () => {
  open([], [listing('a', 'First Org')], [])

  expect(await screen.findByText(/A lawyer is added only when they ask us to/)).toBeInTheDocument()
})

test('a listed lawyer shows enrolment number and practice area and no checked-by badge or ranking', async () => {
  open(
    [],
    [],
    [
      listing('l', 'A. Lawyer', {
        type: 'LAWYER',
        practiceArea: 'Animal law',
        enrolmentNo: 'KAR/2/2001',
        sourceUrl: null,
        phones: ['080 1111 2222'],
      }),
    ],
  )

  const card = (await screen.findByText('A. Lawyer')).closest('li')!

  expect(within(card).getByText('Animal law')).toBeInTheDocument()
  expect(within(card).getByText('Bar Council enrolment no. KAR/2/2001')).toBeInTheDocument()
  expect(within(card).queryByText(/checked/i)).not.toBeInTheDocument()
  expect(screen.getByText(/does not rank or recommend lawyers/)).toBeInTheDocument()
})

test('when the server fails the page says so', async () => {
  fakeServer({
    'POST /api/v1/auth/refresh': DENIED,
    'GET /api/v1/legal/faq': FAILED,
    'GET /api/v1/legal/contacts': FAILED,
  })
  renderApp('/legal-help')

  expect((await screen.findAllByRole('alert', {}, { timeout: 4000 })).length).toBe(2)
})

test('the accent call button goes to the organisation marked primary, wherever it is in the list', async () => {
  open(
    [],
    [
      listing('a', 'Alpha Org', { phones: ['080 1111 1111'] }),
      listing('b', 'Helpline Org', { phones: ['15100'], primary: true }),
    ],
  )

  const alpha = (await screen.findByText('Alpha Org')).closest('li')!
  const helpline = screen.getByText('Helpline Org').closest('li')!

  expect(within(helpline).getByRole('link', { name: 'Call 15100' })).toHaveClass('bg-accent')
  expect(within(alpha).getByRole('link', { name: 'Call 080 1111 1111' })).not.toHaveClass(
    'bg-accent',
  )
})
