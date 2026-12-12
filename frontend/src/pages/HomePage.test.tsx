import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import { expect, test, vi } from 'vitest'
import HomePage from './HomePage'

function renderWithServer(response: Response) {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(response))
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={queryClient}>
      <HomePage />
    </QueryClientProvider>,
  )
}

test('shows that the server is ok', async () => {
  renderWithServer(Response.json({ status: 'ok' }))

  expect(await screen.findByText('Server status: ok')).toBeInTheDocument()
})

test('says when the server cannot be reached', async () => {
  renderWithServer(new Response(null, { status: 500 }))

  expect(await screen.findByText('The server cannot be reached.')).toBeInTheDocument()
})
