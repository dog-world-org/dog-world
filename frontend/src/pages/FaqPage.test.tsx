import { fireEvent, screen, within } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import { forget } from '../auth/session'
import { DENIED, FAILED, fakeServer, renderApp } from '../test-utils'

afterEach(forget)

const faq = (slug: string, topic: string, question: string, more: object = {}) => ({
  slug,
  topic,
  question,
  answer: ['First paragraph.', 'Second paragraph.'],
  lastReviewed: '2026-12-15',
  reviewedBy: null,
  reviewedAt: null,
  vetReviewPending: false,
  sources: [{ url: 'https://example.org/a', title: 'A source', date: '2026-01-01' }],
  ...more,
})

function open(items: object[]) {
  fakeServer({ 'POST /api/v1/auth/refresh': DENIED, 'GET /api/v1/faq': () => Response.json(items) })
  renderApp('/faq')
}

test('questions are grouped under their topic headings in a fixed order', async () => {
  open([
    faq('b', 'NEIGHBOURS', 'Neighbour question?'),
    faq('a', 'RESCUE', 'Rescue question?'),
    faq('c', 'FEEDING', 'Feeding question?'),
  ])

  const headings = await screen.findAllByRole('heading', { level: 2 })

  expect(headings.map((h) => h.textContent)).toEqual([
    'Rescue',
    'Feeding',
    'Neighbours and societies',
  ])
  const rescue = screen.getByRole('region', { name: 'Rescue' })
  expect(within(rescue).getByText('Rescue question?')).toBeInTheDocument()
  expect(within(rescue).queryByText('Feeding question?')).not.toBeInTheDocument()
})

test('a medical answer shows that vet review is pending and a plain one does not', async () => {
  open([
    faq('bite', 'NEIGHBOURS', 'A dog bit someone?', { vetReviewPending: true }),
    faq('feed', 'FEEDING', 'Where to feed?'),
  ])

  const bite = (await screen.findByText('A dog bit someone?')).closest('details')!
  const feed = screen.getByText('Where to feed?').closest('details')!

  expect(within(bite).getByText(/Vet review pending/)).toBeInTheDocument()
  expect(within(feed).queryByText(/Vet review pending/)).not.toBeInTheDocument()
})

test('an answer opens to its paragraphs, date checked, pending lawyer review and sources', async () => {
  open([faq('a', 'RESCUE', 'Rescue question?')])

  const question = await screen.findByText('Rescue question?')
  fireEvent.click(question)
  const item = question.closest('details')!

  expect(within(item).getByText('Second paragraph.')).toBeVisible()
  expect(within(item).getByText(/Checked against its sources on 2026-12-15/)).toBeInTheDocument()
  expect(within(item).getByText(/Reviewed by a lawyer: pending/)).toBeInTheDocument()
  expect(within(item).getByRole('link', { name: 'A source' })).toHaveAttribute(
    'href',
    'https://example.org/a',
  )
})

test('a source inside Dog World opens in the same tab and one outside opens in a new tab', async () => {
  open([
    faq('a', 'RESCUE', 'Q?', {
      sources: [
        { url: '/emergency', title: 'Emergency page', date: null },
        { url: 'https://example.org/x', title: 'Outside', date: null },
      ],
    }),
  ])

  await screen.findByText('Q?')

  expect(screen.getByRole('link', { name: 'Emergency page' })).not.toHaveAttribute('target')
  expect(screen.getByRole('link', { name: 'Outside' })).toHaveAttribute('target', '_blank')
})

test('when the server fails the page says so', async () => {
  fakeServer({ 'POST /api/v1/auth/refresh': DENIED, 'GET /api/v1/faq': FAILED })
  renderApp('/faq')

  expect(await screen.findByRole('alert', {}, { timeout: 4000 })).toHaveTextContent(
    'could not be loaded',
  )
})
