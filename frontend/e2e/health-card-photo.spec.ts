import { expect, test, type Page } from '@playwright/test'
import path from 'node:path'

const email = process.env.E2E_EMAIL
const password = process.env.E2E_PASSWORD

test.skip(!email || !password, 'needs E2E_EMAIL and E2E_PASSWORD')

/** A 3000 x 2000 phone-style JPEG with a GPS position and camera maker in its EXIF data. */
const PHONE_PHOTO = path.join(import.meta.dirname, 'files', 'phone-photo.jpg')

async function token(page: Page) {
  return page.evaluate(async () => {
    const reply = await fetch('/api/v1/auth/refresh', { method: 'POST' })
    return (await reply.json()).accessToken as string
  })
}

test('a pet parent adds a photo; the server keeps a smaller copy without location data', async ({
  page,
}) => {
  await page.goto('/signin')
  await page.getByLabel('Email').fill(email!)
  await page.getByLabel('Password', { exact: true }).fill(password!)
  await page.getByRole('button', { name: 'Sign in' }).last().click()
  await page.waitForURL(/\/account/)

  const auth = { Authorization: `Bearer ${await token(page)}` }
  const created = await page.request.post('/api/v1/me/dogs', {
    headers: auth,
    data: {
      name: `E2E Photo ${Date.now()}`,
      breed: 'Indie',
      birthDateIsApprox: false,
      sterilised: true,
      colour: '',
      health: {
        vaccinations: [],
        parasites: [],
        allergies: [],
        conditions: [],
        medicines: [],
        weights: [],
      },
    },
  })
  expect(created.status()).toBe(201)
  const dog = (await created.json()) as { id: number }

  try {
    await page.goto(`/account/dogs/${dog.id}`, { waitUntil: 'load' })
    await page.getByLabel('Choose a photo of your dog').setInputFiles(PHONE_PHOTO)
    await expect(page.getByRole('button', { name: 'Change photo' })).toBeVisible()
    await expect(page.locator('header img')).toBeVisible()

    const photo = await page.request.get(`/api/v1/me/dogs/${dog.id}/photo`, {
      headers: { Authorization: `Bearer ${await token(page)}` },
    })
    expect(photo.status()).toBe(200)
    expect(photo.headers()['content-type']).toBe('image/jpeg')
    expect(photo.headers()['cache-control']).toContain('private')
    const bytes = (await photo.body()).toString('latin1')
    expect(bytes).not.toContain('Exif')
    expect(bytes).not.toContain('PhoneMaker')

    // Someone without a sign-in cannot load it.
    const anonymous = await page.request.get(`/api/v1/me/dogs/${dog.id}/photo`, {
      headers: { Authorization: '' },
    })
    expect(anonymous.status()).toBe(401)

    await page.getByRole('button', { name: 'Remove photo' }).click()
    await expect(page.getByRole('button', { name: 'Add a photo' })).toBeVisible()
  } finally {
    await page.request.delete(`/api/v1/me/dogs/${dog.id}`, {
      headers: { Authorization: `Bearer ${await token(page)}` },
    })
  }
})
