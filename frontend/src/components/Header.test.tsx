import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { expect, test } from 'vitest'
import Header from './Header'

test('header shows the name and an Emergency link', () => {
  render(
    <MemoryRouter>
      <Header />
    </MemoryRouter>,
  )

  expect(screen.getByRole('link', { name: 'Dog World' })).toHaveAttribute('href', '/')
  expect(screen.getByRole('link', { name: 'Emergency' })).toHaveAttribute('href', '/emergency')
})
