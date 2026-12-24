import { act, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import { forget } from '../auth/session'
import { CONTENT } from '../test-data'
import { DENIED, fakeServer, renderApp } from '../test-utils'

afterEach(() => {
  forget()
  vi.restoreAllMocks()
})

test('with no signal, the page says Emergency and first aid still work, and hides it once back', async () => {
  fakeServer({ ...CONTENT, 'POST /api/v1/auth/refresh': DENIED })
  const online = vi.spyOn(navigator, 'onLine', 'get').mockReturnValue(false)
  renderApp('/')

  const notice = await screen.findByText('No signal.')
  expect(notice.closest('[role="status"]')).toHaveTextContent(
    'Emergency contacts and first aid still work:',
  )

  online.mockReturnValue(true)
  act(() => {
    window.dispatchEvent(new Event('online'))
  })
  expect(screen.queryByText('No signal.')).toBeNull()
})

test('with a signal, there is no notice', async () => {
  fakeServer({ ...CONTENT, 'POST /api/v1/auth/refresh': DENIED })
  renderApp('/')

  await screen.findAllByRole('link', { name: /Emergency/ })
  expect(screen.queryByText('No signal.')).toBeNull()
})
