import { fireEvent, screen, waitFor, within } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import { forget } from '../auth/session'
import { CONTENT, dogReply } from '../test-data'
import { DENIED, fakeServer, renderApp, sentBody, SIGNED_IN, USER } from '../test-utils'

afterEach(forget)

const signedOut = { 'POST /api/v1/auth/refresh': DENIED, ...CONTENT }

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
  fakeServer({
    ...signedOut,
    'GET /api/v1/search?q=tick': () =>
      Response.json([
        {
          type: 'FIRST_AID',
          slug: 'tick-fever',
          title: 'Tick fever signs',
          snippet: 'Weakness and pale gums.',
          url: '/first-aid/tick-fever',
        },
        {
          type: 'HOSPITAL',
          slug: 'cessna-domlur',
          title: 'Cessna',
          snippet: null,
          url: '/directory/cessna-domlur',
        },
      ]),
  })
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
  expect(screen.getByRole('heading', { name: 'Vets, rescue and more' })).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Cessna' })).toHaveAttribute(
    'href',
    '/directory/cessna-domlur',
  )
})

test('first aid says so when no guide has been checked yet, and points to a vet', async () => {
  fakeServer({ ...signedOut, 'GET /api/v1/first-aid': () => Response.json([]) })
  renderApp('/first-aid')

  expect(await screen.findByText(/waiting for a vet to check them/)).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Find a 24x7 vet' })).toHaveAttribute(
    'href',
    '/emergency',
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
  expect(screen.getByText('Vet review pending')).toBeInTheDocument()
  expect(screen.getByText(/Preview: this is waiting for review/)).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Heat guide' })).toHaveAttribute(
    'href',
    'https://www.example.org/heat',
  )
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
  expect(within(list).getAllByText('Toxic')).toHaveLength(3)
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
  await screen.findByText('5 places')
  fireEvent.click(screen.getByRole('button', { name: '24x7' }))

  const status = screen.getByText(/places$/)
  const count = Number(status.textContent?.split(' ')[0])
  expect(count).toBe(2)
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
  const dogs: unknown[] = []
  const server = fakeServer({
    ...SIGNED_IN,
    'GET /api/v1/me/dogs': () => Response.json(dogs),
    'POST /api/v1/me/dogs': (init) => {
      const dog = dogReply({ ...JSON.parse(init!.body as string), id: 8 })
      dogs.push(dog)
      return Response.json(dog, { status: 201 })
    },
  })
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
  expect(sentBody(server, 'POST', '/api/v1/me/dogs')).toMatchObject({
    name: 'Kaju',
    breed: 'Indie',
    birthDate: '2025-03-01',
    health: { vaccinations: [] },
  })
})

test('a dog can be added without a birth date', async () => {
  const server = fakeServer({
    ...SIGNED_IN,
    'GET /api/v1/me/dogs': () => Response.json([]),
    'POST /api/v1/me/dogs': (init) =>
      Response.json(dogReply({ ...JSON.parse(init!.body as string), id: 9 }), { status: 201 }),
  })
  renderApp('/account/dogs')
  fireEvent.click(await screen.findByRole('button', { name: 'Add a dog' }))
  fireEvent.change(screen.getByLabelText('Name'), { target: { value: 'Moti' } })
  fireEvent.click(screen.getByRole('button', { name: 'Save dog' }))

  await screen.findByRole('button', { name: 'Add a dog' })
  expect(sentBody(server, 'POST', '/api/v1/me/dogs')).toMatchObject({
    name: 'Moti',
    birthDate: null,
  })
})

test('an ADMIN sees user actions only for USERs and no OWNER email', async () => {
  fakeServer({
    ...SIGNED_IN,
    'GET /api/v1/me': () => Response.json({ ...USER, role: 'ADMIN' }),
    'GET /api/v1/admin/dashboard': () =>
      Response.json({
        uncheckedPlaces: 25,
        openSuggestions: 0,
        firstAidWaitingForVet: 10,
        users: 3,
      }),
    'GET /api/v1/admin/users?size=100': () =>
      Response.json({
        items: [
          {
            id: 5,
            email: null,
            displayName: 'Rishi',
            role: 'OWNER',
            status: 'ACTIVE',
            emailVerified: true,
          },
          {
            id: 1,
            email: USER.email,
            displayName: 'Asha',
            role: 'ADMIN',
            status: 'ACTIVE',
            emailVerified: true,
          },
          {
            id: 6,
            email: 'ravi@example.org',
            displayName: 'Ravi',
            role: 'USER',
            status: 'ACTIVE',
            emailVerified: true,
          },
        ],
        page: 0,
        size: 100,
        total: 3,
      }),
  })
  renderApp('/admin')
  expect(await screen.findByText('25')).toBeInTheDocument()
  fireEvent.click(await screen.findByRole('button', { name: 'Users and roles' }))

  const owner = (await screen.findByText('Rishi')).closest('li')!
  expect(within(owner).getByText('Hidden')).toBeInTheDocument()
  expect(within(owner).queryByRole('button')).not.toBeInTheDocument()
  const me = (await screen.findByText('Asha')).closest('li')!
  expect(within(me).queryByRole('button')).not.toBeInTheDocument()
  const user = screen.getByText('Ravi').closest('li')!
  expect(within(user).getByRole('button', { name: 'Disable' })).toBeInTheDocument()
  expect(within(user).queryByRole('combobox', { name: 'Change role' })).not.toBeInTheDocument()
})

test('the directory lists places open now before closed ones', async () => {
  fakeServer(signedOut)
  renderApp('/directory')
  await screen.findByText('5 places')

  const states = screen
    .getAllByText(/^(Reported open 24 hours|Open now|Hours not known|Closed now)/)
    .map((line) =>
      line.textContent!.startsWith('Closed') ? 2 : line.textContent!.startsWith('Hours') ? 1 : 0,
    )
  expect(states).toEqual([...states].sort())
  expect(states[0]).toBe(0)
})

test('an unknown address shows the not-found page with a way to Emergency', async () => {
  fakeServer(signedOut)
  renderApp('/no-such-page')

  expect(
    await screen.findByRole('heading', { name: 'We could not find that page' }),
  ).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Emergency help' })).toHaveAttribute('href', '/emergency')
})

test('an unknown breed shows the not-found page, not an empty page', async () => {
  fakeServer(signedOut)
  renderApp('/breeds/no-such-breed')

  expect(
    await screen.findByRole('heading', { name: 'We could not find that page' }),
  ).toBeInTheDocument()
})

test('a list that fails to load says so and offers to try again', async () => {
  fakeServer({ ...signedOut, 'GET /api/v1/foods': () => new Response(null, { status: 500 }) })
  renderApp('/is-it-safe')

  expect(await screen.findByRole('alert')).toHaveTextContent('We could not load this.')
  expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument()
})

test('reporting a problem asks a signed-out person to sign in first', async () => {
  fakeServer(signedOut)
  renderApp('/directory/cessna-domlur')
  fireEvent.click(await screen.findByRole('button', { name: /Something wrong/ }))

  const ask = screen.getByText(/Please sign in so we can follow up/)
  expect(within(ask).getByRole('link', { name: 'Sign in' })).toHaveAttribute('href', '/signin')
})

test('a signed-in person reports a wrong number and the admin queue gets it', async () => {
  const server = fakeServer({
    ...SIGNED_IN,
    ...CONTENT,
    'POST /api/v1/me/suggestions': () => Response.json({ id: 1 }, { status: 201 }),
  })
  renderApp('/directory/cessna-domlur')
  fireEvent.click(await screen.findByRole('button', { name: /Something wrong/ }))
  fireEvent.change(screen.getByLabelText('What is wrong?'), {
    target: { value: 'The second number does not work.' },
  })
  fireEvent.click(screen.getByRole('button', { name: 'Send' }))

  expect(await screen.findByText('Thank you. We will check it.')).toBeInTheDocument()
  expect(sentBody(server, 'POST', '/api/v1/me/suggestions')).toEqual({
    targetType: 'PLACE',
    targetLabel: 'Cessna Lifeline Veterinary Hospital (cessna-domlur)',
    message: 'The second number does not work.',
  })
})

test('feeding spots say so when the official list is not entered yet', async () => {
  fakeServer({ ...signedOut, 'GET /api/v1/feeding-spots': () => Response.json([]) })
  renderApp('/street-dogs/feeding-spots')

  expect(await screen.findByText(/No official feeding spots are listed yet/)).toBeInTheDocument()
  expect(screen.getByRole('link', { name: /Call 1533/ })).toHaveAttribute('href', 'tel:1533')
  expect(screen.getByRole('link', { name: 'Your rights as a feeder' })).toHaveAttribute(
    'href',
    '/street-dogs',
  )
  expect(screen.queryByRole('button', { name: 'Map' })).not.toBeInTheDocument()
})

test('an admin records a vet review from the document, and the guide is no longer waiting', async () => {
  let reviewed = false
  const row = () => ({
    id: 7,
    kind: 'FIRST_AID',
    slug: 'poisoning',
    title: 'Poisoning',
    status: 'IN_REVIEW',
    vetReviewPending: !reviewed,
    updatedAt: '2026-12-24T10:00:00Z',
  })
  const server = fakeServer({
    ...SIGNED_IN,
    'GET /api/v1/me': () => Response.json({ ...USER, role: 'ADMIN' }),
    'GET /api/v1/admin/dashboard': () =>
      Response.json({ uncheckedPlaces: 0, openSuggestions: 0, firstAidWaitingForVet: 1, users: 1 }),
    'GET /api/v1/admin/articles?size=100&q=': () =>
      Response.json({ items: [row()], page: 0, size: 100, total: 1 }),
    'PUT /api/v1/admin/articles/7/review': () => {
      reviewed = true
      return Response.json({ id: 7, status: 'IN_REVIEW', form: {} })
    },
  })
  renderApp('/admin')
  fireEvent.click(await screen.findByRole('button', { name: 'Content' }))
  fireEvent.click(await screen.findByRole('button', { name: 'Record vet review' }))
  fireEvent.change(screen.getByLabelText('Vet’s name'), { target: { value: 'Dr A. Rao' } })
  fireEvent.change(screen.getByLabelText('Registration number (optional)'), {
    target: { value: 'KVC-1234' },
  })
  fireEvent.change(screen.getByLabelText('Reviewed on'), { target: { value: '2026-12-20' } })
  fireEvent.click(screen.getByRole('button', { name: 'Save review' }))

  await waitFor(() =>
    expect(screen.queryByRole('button', { name: 'Record vet review' })).not.toBeInTheDocument(),
  )
  expect(sentBody(server, 'PUT', '/api/v1/admin/articles/7/review')).toEqual({
    name: 'Dr A. Rao',
    registrationNo: 'KVC-1234',
    reviewedAt: '2026-12-20',
  })
})

test('a rescue group without a donation page is listed with its contacts and marked unchecked', async () => {
  fakeServer({
    ...signedOut,
    'GET /api/v1/ngos': () =>
      Response.json([
        {
          slug: 'charlies',
          name: "Charlie's Animal Rescue Centre",
          area: 'Yelahanka',
          does: [],
          about: null,
          website: 'https://charlies.example',
          phones: ['+91 98450 00000'],
          whatsapp: null,
          donateUrl: null,
          upi: null,
          fcra: false,
          verified: false,
          sourceUrl: 'https://charlies.example',
        },
      ]),
  })
  renderApp('/support')

  const card = (
    await screen.findByRole('heading', { name: "Charlie's Animal Rescue Centre" })
  ).closest('li')!
  expect(within(card).getByText('Not yet checked')).toBeInTheDocument()
  expect(within(card).getByRole('link', { name: /Call \+91 98450 00000/ })).toHaveAttribute(
    'href',
    'tel:+919845000000',
  )
  expect(within(card).getByRole('link', { name: /Visit their site/ })).toHaveAttribute(
    'href',
    'https://charlies.example',
  )
  expect(within(card).queryByRole('link', { name: /Donate/ })).not.toBeInTheDocument()
})

const ADMIN_SERVER = {
  ...SIGNED_IN,
  'GET /api/v1/me': () => Response.json({ ...USER, role: 'ADMIN' }),
  'GET /api/v1/admin/dashboard': () =>
    Response.json({ uncheckedPlaces: 1, openSuggestions: 0, firstAidWaitingForVet: 0, users: 1 }),
  'GET /api/v1/admin/places?size=100&unchecked=true&q=': () =>
    Response.json({
      items: [
        {
          id: 4,
          type: 'HOSPITAL',
          slug: 'cessna-domlur',
          name: 'Cessna Lifeline',
          area: 'Domlur',
          city: 'Bengaluru',
          status: 'PUBLISHED',
          verified: false,
          verifiedAt: null,
          updatedAt: '2026-12-24T10:00:00Z',
        },
      ],
      page: 0,
      size: 100,
      total: 1,
    }),
}

test('an admin adds an approved feeding spot with its own fields', async () => {
  const server = fakeServer({
    ...ADMIN_SERVER,
    'POST /api/v1/admin/places': () => Response.json({ id: 9 }, { status: 201 }),
  })
  renderApp('/admin')
  fireEvent.click(await screen.findByRole('button', { name: 'Places' }))
  fireEvent.click(await screen.findByRole('button', { name: 'Add a place' }))
  fireEvent.change(await screen.findByLabelText('Type'), { target: { value: 'FEEDING_SPOT' } })
  fireEvent.change(screen.getByLabelText('Name'), { target: { value: 'Ward 150 feeding point' } })
  fireEvent.change(screen.getByLabelText('Approved by (for example GBA)'), {
    target: { value: 'GBA' },
  })
  fireEvent.change(screen.getByLabelText(/^Feeding times/), { target: { value: '7 am and 7 pm' } })
  fireEvent.change(screen.getByLabelText(/^Latitude/), { target: { value: '12.9716' } })
  fireEvent.change(screen.getByLabelText(/^Longitude/), { target: { value: '77.5946' } })
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))

  await screen.findByRole('button', { name: 'Add a place' })
  await waitFor(() => expect(sentBody(server, 'POST', '/api/v1/admin/places')).toBeDefined())
  expect(sentBody(server, 'POST', '/api/v1/admin/places')).toMatchObject({
    type: 'FEEDING_SPOT',
    name: 'Ward 150 feeding point',
    slug: 'ward-150-feeding-point',
    city: 'Bengaluru',
    latitude: 12.9716,
    longitude: 77.5946,
    phones: [],
    details: { approving_body: 'GBA', times: '7 am and 7 pm', location_approx: 'false' },
  })
})

test("correcting a place's map position keeps its other details and drops rough area", async () => {
  const server = fakeServer({
    ...ADMIN_SERVER,
    'GET /api/v1/admin/places/4': () =>
      Response.json({
        id: 4,
        status: 'PUBLISHED',
        verified: false,
        form: {
          type: 'HOSPITAL',
          slug: 'cessna-domlur',
          name: 'Cessna Lifeline',
          city: 'Bengaluru',
          area: 'Domlur',
          ward: null,
          address: null,
          latitude: 12.96,
          longitude: 77.64,
          phones: ['+91 76763 65365'],
          whatsapp: null,
          website: null,
          hours: {},
          is24x7: true,
          details: {
            location_approx: 'true',
            source_url: 'https://cessna.example',
            price_note: 'x',
          },
        },
      }),
    'PUT /api/v1/admin/places/4': () => Response.json({ id: 4 }),
  })
  renderApp('/admin')
  fireEvent.click(await screen.findByRole('button', { name: 'Places' }))
  fireEvent.click(await screen.findByRole('button', { name: 'Edit' }))
  fireEvent.change(await screen.findByLabelText(/^Latitude/), { target: { value: '12.9612' } })
  fireEvent.click(screen.getByLabelText('The position is only the rough area'))
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))

  await waitFor(() => expect(sentBody(server, 'PUT', '/api/v1/admin/places/4')).toBeDefined())
  expect(sentBody(server, 'PUT', '/api/v1/admin/places/4')).toMatchObject({
    latitude: 12.9612,
    longitude: 77.64,
    phones: ['+91 76763 65365'],
    is24x7: true,
    details: { location_approx: 'false', source_url: 'https://cessna.example', price_note: 'x' },
  })
})
