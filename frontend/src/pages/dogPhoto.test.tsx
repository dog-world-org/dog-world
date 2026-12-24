import { fireEvent, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { forget } from '../auth/session'
import { dogReply } from '../test-data'
import { fakeServer, renderApp, SIGNED_IN } from '../test-utils'

beforeEach(() => {
  // jsdom has no picture addresses; the app only needs one to put in <img src>.
  vi.stubGlobal(
    'URL',
    Object.assign(URL, { createObjectURL: () => 'blob:photo', revokeObjectURL: () => {} }),
  )
})
afterEach(forget)

const choose = (file: File) =>
  fireEvent.change(screen.getByLabelText('Choose a photo of your dog'), {
    target: { files: [file] },
  })

const PHOTO = new File([new Uint8Array([0xff, 0xd8, 0xff])], 'bruno.jpg', { type: 'image/jpeg' })

test('adding a photo uploads it as a form and shows it in place of the letter', async () => {
  const fetch = fakeServer({
    ...SIGNED_IN,
    'GET /api/v1/me/dogs/1': () => Response.json(dogReply({ id: 1 })),
    'POST /api/v1/me/dogs/1/photo': () => Response.json(dogReply({ id: 1, photoMediaId: 41 })),
    'GET /api/v1/me/dogs/1/photo': () =>
      new Response('jpeg', { headers: { 'Content-Type': 'image/jpeg' } }),
  })
  renderApp('/account/dogs/1')

  fireEvent.click(await screen.findByRole('button', { name: 'Add a photo' }))
  choose(PHOTO)

  expect(await screen.findByRole('button', { name: 'Change photo' })).toBeInTheDocument()
  const upload = fetch.mock.calls.find(
    ([path, init]) => path === '/api/v1/me/dogs/1/photo' && init?.method === 'POST',
  )!
  const sent = upload[1]!.body as FormData
  expect(sent.get('photo')).toBeInstanceOf(Blob)
  expect(new Headers(upload[1]!.headers).get('Authorization')).toBe('Bearer token-1')
  // The photo is decoration next to the name, so it has an empty alt text.
  await expect.poll(() => document.querySelector('img')?.getAttribute('src')).toBe('blob:photo')
})

test('a file that is not a photo shows what to do and keeps the dog as it was', async () => {
  fakeServer({
    ...SIGNED_IN,
    'GET /api/v1/me/dogs/1': () => Response.json(dogReply({ id: 1 })),
    'POST /api/v1/me/dogs/1/photo': () =>
      Response.json({ code: 'photo.unreadable' }, { status: 400 }),
  })
  renderApp('/account/dogs/1')

  await screen.findByRole('button', { name: 'Add a photo' })
  choose(PHOTO)

  expect(await screen.findByRole('alert')).toHaveTextContent(
    'This file is not a photo we can use. Please choose a JPEG or PNG picture.',
  )
  expect(screen.getByRole('button', { name: 'Add a photo' })).toBeInTheDocument()
})

test('removing the photo asks the server and brings back the letter', async () => {
  const fetch = fakeServer({
    ...SIGNED_IN,
    'GET /api/v1/me/dogs/1': () => Response.json(dogReply({ id: 1, photoMediaId: 41 })),
    'GET /api/v1/me/dogs/1/photo': () =>
      new Response('jpeg', { headers: { 'Content-Type': 'image/jpeg' } }),
    'DELETE /api/v1/me/dogs/1/photo': () => Response.json(dogReply({ id: 1, photoMediaId: null })),
  })
  renderApp('/account/dogs/1')

  fireEvent.click(await screen.findByRole('button', { name: 'Remove photo' }))

  expect(await screen.findByRole('button', { name: 'Add a photo' })).toBeInTheDocument()
  expect(fetch).toHaveBeenCalledWith(
    '/api/v1/me/dogs/1/photo',
    expect.objectContaining({ method: 'DELETE' }),
  )
  expect(document.querySelector('img')).toBeNull()
})

test('the photo is private: the page says only the owner can see it', async () => {
  fakeServer({ ...SIGNED_IN, 'GET /api/v1/me/dogs/1': () => Response.json(dogReply({ id: 1 })) })
  renderApp('/account/dogs/1')

  expect(await screen.findByText(/Only you can see this photo/)).toBeInTheDocument()
})
