import { fireEvent, screen, within } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import { forget } from '../auth/session'
import { DENIED, fakeServer, renderApp, SIGNED_IN, USER } from '../test-utils'

afterEach(forget)

const signedOut = { 'POST /api/v1/auth/refresh': DENIED }

test('"More" opens every section grouped by need, and Sign in for signed-out people', async () => {
  fakeServer(signedOut)
  renderApp('/')
  fireEvent.click(await screen.findByRole('button', { name: 'More' }))

  const sheet = screen.getByRole('dialog', { name: 'More' })
  for (const group of ['Get help', 'Care for your dog', 'Street dogs', 'Give'])
    expect(within(sheet).getByRole('heading', { name: group })).toBeInTheDocument()
  expect(within(sheet).getByRole('link', { name: 'Feeding spots' })).toHaveAttribute(
    'href',
    '/street-dogs/feeding-spots',
  )
  expect(within(sheet).getByRole('link', { name: 'Sign in' })).toHaveAttribute('href', '/signin')
})

test('the header search goes to the search page with grouped results', async () => {
  fakeServer(signedOut)
  renderApp('/')
  const box = (await screen.findAllByRole('searchbox', { name: 'Search Dog World' }))[0]
  fireEvent.change(box, { target: { value: 'tick' } })
  fireEvent.submit(box.closest('form')!)

  expect(await screen.findByRole('heading', { name: 'Search' })).toBeInTheDocument()
  expect(await screen.findByRole('heading', { name: 'First aid' })).toBeInTheDocument()
  expect(screen.getByRole('link', { name: /Tick fever signs/ })).toHaveAttribute(
    'href',
    '/first-aid/tick-fever',
  )
})

test('first aid search narrows the guides to what was typed', async () => {
  fakeServer(signedOut)
  renderApp('/first-aid')
  fireEvent.change(await screen.findByLabelText('What do you see?'), {
    target: { value: 'panting' },
  })

  const links = screen
    .getAllByRole('link')
    .filter((link) => link.getAttribute('href')?.startsWith('/first-aid/'))
  expect(links.map((link) => link.getAttribute('href'))).toEqual(['/first-aid/heatstroke'])
})

test('a first aid guide shows red flags, numbered steps and that vet review is pending', async () => {
  fakeServer(signedOut)
  renderApp('/first-aid/heatstroke')

  expect(await screen.findByRole('heading', { name: 'Heatstroke' })).toBeInTheDocument()
  expect(screen.getByText('Go to a vet now if you see:')).toBeInTheDocument()
  const steps = screen.getByRole('heading', { name: 'What to do' }).closest('section')!
  expect(within(steps).getAllByRole('listitem')).toHaveLength(4)
  expect(screen.getByText('Vet review pending.')).toBeInTheDocument()
})

test('the food checker says why a food is toxic and links to first aid', async () => {
  fakeServer(signedOut)
  renderApp('/is-it-safe')
  fireEvent.change(await screen.findByLabelText('Food or plant'), { target: { value: 'xylitol' } })

  const answer = (await screen.findByRole('heading', { level: 2, name: /Sugar-free gum/ })).closest(
    'article',
  )!
  expect(within(answer).getByText('Toxic')).toBeInTheDocument()
  expect(within(answer).getByRole('link', { name: 'My dog ate this: what to do' })).toHaveAttribute(
    'href',
    '/first-aid/poisoning',
  )
})

test('the food list filters to toxic foods only', async () => {
  fakeServer(signedOut)
  renderApp('/is-it-safe')
  fireEvent.click(await screen.findByRole('button', { name: 'Toxic' }))

  const list = screen
    .getByRole('heading', { name: 'All foods A to Z' })
    .closest('section')!
    .querySelector('ul')!
  expect(within(list).queryByText('Safe')).not.toBeInTheDocument()
  expect(within(list).getAllByText('Toxic').length).toBeGreaterThan(5)
})

test('the breed filter "Copes with heat" leaves out the Labrador and the Husky', async () => {
  fakeServer(signedOut)
  renderApp('/breeds')
  await screen.findByRole('link', { name: /Labrador/ })
  fireEvent.click(screen.getByRole('button', { name: 'Copes with heat' }))

  expect(screen.queryByRole('link', { name: /Labrador/ })).not.toBeInTheDocument()
  expect(screen.queryByRole('link', { name: /Husky/ })).not.toBeInTheDocument()
  expect(screen.getByRole('link', { name: /Indie/ })).toBeInTheDocument()
})

test('a breed page opens on Overview and switches to Health', async () => {
  fakeServer(signedOut)
  renderApp('/breeds/labrador')
  fireEvent.click(await screen.findByRole('tab', { name: 'Health' }))

  expect(screen.getByRole('tab', { name: 'Health' })).toHaveAttribute('aria-selected', 'true')
  expect(screen.getByText('Hip and elbow dysplasia')).toBeInTheDocument()
})

test('the directory "24x7" filter keeps only places open around the clock, each marked unchecked', async () => {
  fakeServer(signedOut)
  renderApp('/directory')
  await screen.findByText(/29 places/)
  fireEvent.click(screen.getByRole('button', { name: '24x7' }))

  const status = screen.getByText(/places$/)
  const count = Number(status.textContent?.split(' ')[0])
  expect(count).toBeGreaterThan(5)
  expect(count).toBeLessThan(29)
  expect(screen.getAllByText('Not yet checked')).toHaveLength(count)
  expect(screen.getAllByText('Reported open 24 hours: call to confirm')).toHaveLength(count)
})

test('a directory entry dials its numbers and names its source', async () => {
  fakeServer(signedOut)
  renderApp('/directory/cessna-domlur')

  expect(
    await screen.findByRole('heading', { name: 'Cessna Lifeline Veterinary Hospital' }),
  ).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Call +91 76763 65365' })).toHaveAttribute(
    'href',
    'tel:+917676365365',
  )
  expect(screen.getByRole('link', { name: 'cessnalifeline.com' })).toBeInTheDocument()
})

test('Health Card needs you to sign in', async () => {
  fakeServer(signedOut)
  renderApp('/account/dogs')

  expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
})

test('a signed-in person adds a dog to their Health Card', async () => {
  fakeServer(SIGNED_IN)
  renderApp('/account/dogs')
  fireEvent.click(await screen.findByRole('button', { name: 'Add a dog' }))
  fireEvent.change(screen.getByLabelText('Name'), { target: { value: 'Kaju' } })
  fireEvent.change(screen.getByLabelText('Birth date (a guess is fine)'), {
    target: { value: '2025-03-01' },
  })
  fireEvent.click(screen.getByRole('button', { name: 'Save dog' }))

  const card = await screen.findByRole('link', { name: /Kaju/ })
  expect(card).toHaveTextContent('Indie')
  expect(card).toHaveTextContent('Up to date')
})

test('an ADMIN sees user actions only for USERs and no OWNER email', async () => {
  fakeServer({ ...SIGNED_IN, 'GET /api/v1/me': () => Response.json({ ...USER, role: 'ADMIN' }) })
  renderApp('/admin')
  fireEvent.click(await screen.findByRole('button', { name: 'Users and roles' }))

  const owner = screen.getByText('Rishi').closest('li')!
  expect(within(owner).getByText('Hidden')).toBeInTheDocument()
  expect(within(owner).queryByRole('button')).not.toBeInTheDocument()
  const user = screen.getByText('Asha').closest('li')!
  expect(within(user).getByRole('button', { name: 'Disable' })).toBeInTheDocument()
  expect(within(user).queryByRole('button', { name: 'Change role' })).not.toBeInTheDocument()
})

test('the directory lists places open now before closed ones', async () => {
  fakeServer(signedOut)
  renderApp('/directory')
  await screen.findByText(/29 places/)

  const states = screen
    .getAllByText(/^(Reported open 24 hours|Open now|Hours not known|Closed now)/)
    .map((line) =>
      line.textContent!.startsWith('Closed') ? 2 : line.textContent!.startsWith('Hours') ? 1 : 0,
    )
  expect(states).toEqual([...states].sort())
  expect(states[0]).toBe(0)
})
