import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { expect, test } from 'vitest'
import App from './App'

test('the emergency page tells people to call a vet', () => {
  render(
    <QueryClientProvider client={new QueryClient()}>
      <MemoryRouter initialEntries={['/emergency']}>
        <App />
      </MemoryRouter>
    </QueryClientProvider>,
  )

  expect(screen.getByText(/call your nearest vet now/)).toBeInTheDocument()
})
