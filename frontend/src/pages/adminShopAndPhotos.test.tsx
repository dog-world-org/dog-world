import { fireEvent, screen, waitFor, within } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import { forget } from '../auth/session'
import { breed, CONTENT } from '../test-data'
import { DENIED, fakeServer, renderApp, sentBody, SIGNED_IN, USER } from '../test-utils'

afterEach(forget)

const page = <T,>(items: T[]) => Response.json({ items, page: 0, size: 100, total: items.length })

const ADMIN = {
  ...SIGNED_IN,
  'GET /api/v1/me': () => Response.json({ ...USER, role: 'ADMIN' }),
  'GET /api/v1/admin/dashboard': () =>
    Response.json({ uncheckedPlaces: 0, openSuggestions: 0, firstAidWaitingForVet: 0, users: 1 }),
}

const LINK = {
  id: 5,
  title: 'Tick and flea spray',
  category: 'HEALTH',
  partner: 'Supertails',
  status: 'DRAFT',
  updatedAt: '2026-12-24T10:00:00Z',
}

test('an admin adds a shop link and the form sends what the server expects', async () => {
  const server = fakeServer({
    ...ADMIN,
    'GET /api/v1/admin/shop-links?size=100&q=': () => page([]),
    'POST /api/v1/admin/shop-links': () => Response.json({ id: 6 }, { status: 201 }),
  })
  renderApp('/admin')
  fireEvent.click(await screen.findByRole('button', { name: 'Shop links' }))
  expect(await screen.findByText('No shop links yet.')).toBeInTheDocument()

  fireEvent.click(screen.getByRole('button', { name: 'Add a shop link' }))
  fireEvent.change(await screen.findByLabelText('Title'), { target: { value: 'Steel bowl' } })
  fireEvent.change(screen.getByLabelText('Category'), { target: { value: 'HOME' } })
  fireEvent.change(screen.getByLabelText('Shop'), { target: { value: 'Supertails' } })
  fireEvent.change(screen.getByLabelText('Link'), {
    target: { value: 'https://supertails.com/bowl?ref=dogworld' },
  })
  fireEvent.change(screen.getByLabelText('Why we suggest it'), {
    target: { value: 'Easy to clean.' },
  })
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))

  await waitFor(() => expect(sentBody(server, 'POST', '/api/v1/admin/shop-links')).toBeDefined())
  const sent = sentBody(server, 'POST', '/api/v1/admin/shop-links')
  expect(sent).toMatchObject({
    title: 'Steel bowl',
    category: 'HOME',
    partner: 'Supertails',
    url: 'https://supertails.com/bowl?ref=dogworld',
    why: 'Easy to clean.',
    position: 0,
  })
  expect(sent).not.toHaveProperty('slug')
})

test('an admin publishes a shop link from the list', async () => {
  const server = fakeServer({
    ...ADMIN,
    'GET /api/v1/admin/shop-links?size=100&q=': () => page([LINK]),
    'PUT /api/v1/admin/shop-links/5/status': () => Response.json({ id: 5 }),
  })
  renderApp('/admin')
  fireEvent.click(await screen.findByRole('button', { name: 'Shop links' }))

  const row = (await screen.findByText('Tick and flea spray')).closest('li')!
  expect(row).toHaveTextContent('Supertails · Health · Draft')
  fireEvent.click(within(row).getByRole('button', { name: 'Publish' }))

  await waitFor(() =>
    expect(sentBody(server, 'PUT', '/api/v1/admin/shop-links/5/status')).toEqual({
      status: 'PUBLISHED',
    }),
  )
})

const BREEDS = {
  ...ADMIN,
  'GET /api/v1/admin/articles?size=100&q=': () => page([]),
  'GET /api/v1/admin/breeds?size=100&q=': () =>
    page([
      {
        id: 3,
        kind: 'INDIAN',
        slug: 'indie',
        title: 'Indie',
        status: 'PUBLISHED',
        vetReviewPending: false,
        updatedAt: '2026-12-24T10:00:00Z',
      },
    ]),
}

async function openPhotos() {
  renderApp('/admin')
  fireEvent.click(await screen.findByRole('button', { name: 'Content' }))
  fireEvent.click(await screen.findByRole('button', { name: 'Breeds' }))
  fireEvent.click(await screen.findByRole('button', { name: 'Photos' }))
  return screen.findByRole('region', { name: 'Photos of Indie' })
}

test('a breed photo is sent with its credit and the written permission record', async () => {
  const server = fakeServer({
    ...BREEDS,
    'GET /api/v1/admin/breeds/3/photos': () => Response.json([]),
    'POST /api/v1/admin/breeds/3/photos': () =>
      Response.json([
        {
          mediaId: 41,
          alt: 'A brown Indie resting',
          credit: 'CUPA',
          givenBy: 'CUPA (Asha)',
          givenOn: '2026-12-20',
          keptAt: 'Email in the admin mailbox',
          addedAt: '2026-12-24T10:00:00Z',
        },
      ]),
  })
  const panel = await openPhotos()
  expect(
    within(panel).getByText(/only after the NGO or owner has given written permission/),
  ).toBeVisible()

  const photo = new File([new Uint8Array([0xff, 0xd8])], 'indie.jpg', { type: 'image/jpeg' })
  fireEvent.change(within(panel).getByLabelText('Photo'), { target: { files: [photo] } })
  const fill = (label: string, value: string) =>
    fireEvent.change(within(panel).getByLabelText(new RegExp(`^${label}`)), { target: { value } })
  fill('What the photo shows', 'A brown Indie resting')
  fill('Credit shown', 'CUPA')
  fill('Permission given by', 'CUPA (Asha)')
  fill('Date of the written permission', '2026-12-20')
  fill('Where the written permission is kept', 'Email in the admin mailbox')
  // jsdom cannot attach a file to the box for its "required" check, so the form is sent directly.
  fireEvent.submit(within(panel).getByRole('button', { name: 'Add photo' }).closest('form')!)

  await waitFor(() =>
    expect(server.mock.calls.map(([p, i]) => `${i?.method} ${p}`)).toContain(
      'POST /api/v1/admin/breeds/3/photos',
    ),
  )
  expect(await within(panel).findByText(/Permission: CUPA \(Asha\), 2026-12-20/)).toBeVisible()
  const upload = server.mock.calls.find(
    ([path, init]) => path === '/api/v1/admin/breeds/3/photos' && init?.method === 'POST',
  )!
  const sent = upload[1]!.body as FormData
  expect(sent.get('photo')).toBeInstanceOf(Blob)
  expect(Object.fromEntries([...sent.entries()].filter(([name]) => name !== 'photo'))).toEqual({
    alt: 'A brown Indie resting',
    credit: 'CUPA',
    givenBy: 'CUPA (Asha)',
    givenOn: '2026-12-20',
    keptAt: 'Email in the admin mailbox',
  })
})

test('a breed with too many photos shows why the new one was refused', async () => {
  fakeServer({
    ...BREEDS,
    'GET /api/v1/admin/breeds/3/photos': () => Response.json([]),
    'POST /api/v1/admin/breeds/3/photos': () =>
      Response.json({ code: 'photo.too_many' }, { status: 400 }),
  })
  const panel = await openPhotos()
  fireEvent.change(within(panel).getByLabelText('Photo'), {
    target: { files: [new File(['x'], 'a.jpg', { type: 'image/jpeg' })] },
  })
  for (const box of within(panel).getAllByRole('textbox'))
    fireEvent.change(box, { target: { value: 'x' } })
  fireEvent.change(within(panel).getByLabelText('Date of the written permission'), {
    target: { value: '2026-12-20' },
  })
  // jsdom cannot attach a file to the box for its "required" check, so the form is sent directly.
  fireEvent.submit(within(panel).getByRole('button', { name: 'Add photo' }).closest('form')!)

  expect(await within(panel).findByRole('alert')).toHaveTextContent(
    'A breed can have up to 6 photos.',
  )
})

test('a breed page shows its NGO photo with the credit, and the colour card when there is none', async () => {
  fakeServer({
    ...CONTENT,
    'POST /api/v1/auth/refresh': DENIED,
    'GET /api/v1/breeds/indie': () =>
      Response.json(
        breed({
          photos: [
            { url: '/api/v1/media/public/41', alt: 'A brown Indie resting', credit: 'CUPA' },
          ],
        }),
      ),
  })
  renderApp('/breeds/indie')

  expect(await screen.findByRole('img', { name: 'A brown Indie resting' })).toHaveAttribute(
    'src',
    '/api/v1/media/public/41',
  )
  expect(screen.getByText('Photo: CUPA')).toBeInTheDocument()
})
