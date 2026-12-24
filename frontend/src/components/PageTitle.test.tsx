import { fireEvent, screen, waitFor, within } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import { forget } from '../auth/session'
import { CONTENT } from '../test-data'
import { DENIED, fakeServer, renderApp } from '../test-utils'

afterEach(forget)

const signedOut = { ...CONTENT, 'POST /api/v1/auth/refresh': DENIED }

test('the browser title names the page, once its heading has loaded', async () => {
  fakeServer(signedOut)
  renderApp('/first-aid/heatstroke')

  await screen.findByRole('heading', { level: 1, name: 'Heatstroke' })
  await waitFor(() => expect(document.title).toBe('Heatstroke | Dog World'))
})

test('moving to another page puts the focus on its heading, so a screen reader announces it', async () => {
  fakeServer(signedOut)
  renderApp('/first-aid')
  await screen.findByRole('heading', { level: 1, name: 'First aid' })
  expect(document.activeElement).not.toBe(screen.getByRole('heading', { level: 1 }))

  fireEvent.click(within(screen.getAllByRole('banner')[0]).getByRole('link', { name: 'Emergency' }))

  const heading = await screen.findByRole('heading', { level: 1, name: 'Emergency' })
  await waitFor(() => expect(document.activeElement).toBe(heading))
  expect(document.title).toBe('Emergency | Dog World')
})
