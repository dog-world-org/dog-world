import { expect, test, type Page } from '@playwright/test'
import path from 'node:path'

const email = process.env.E2E_EMAIL
const password = process.env.E2E_PASSWORD

test.skip(!email || !password, 'needs E2E_EMAIL and E2E_PASSWORD of an OWNER or ADMIN')

const PHOTO = path.join(import.meta.dirname, 'files', 'phone-photo.jpg')

async function signIn(page: Page) {
  await page.goto('/signin')
  await page.getByLabel('Email').fill(email!)
  await page.getByLabel('Password', { exact: true }).fill(password!)
  await page.getByRole('button', { name: 'Sign in' }).last().click()
  await page.waitForURL(/\/account/)
}

async function token(page: Page) {
  return page.evaluate(async () => {
    const reply = await fetch('/api/v1/auth/refresh', { method: 'POST' })
    return (await reply.json()).accessToken as string
  })
}

test('an admin adds a shop link, publishes it, and it shows in the shop', async ({ page }) => {
  await signIn(page)
  const title = `E2E bowl ${Date.now()}`
  await page.goto('/admin', { waitUntil: 'load' })
  await page.getByRole('button', { name: 'Shop links' }).click()
  await page.getByRole('button', { name: 'Add a shop link' }).click()
  await page.getByLabel('Title', { exact: true }).fill(title)
  await page.getByLabel('Category', { exact: true }).selectOption('HOME')
  await page.getByLabel('Shop', { exact: true }).fill('Supertails')
  await page.getByLabel('Link', { exact: true }).fill('https://supertails.com/e2e-bowl')
  await page.getByRole('button', { name: 'Save' }).click()

  const row = page.locator('li', { hasText: title })
  await row.getByRole('button', { name: 'Publish' }).click()
  await expect(row.getByRole('button', { name: 'Hide' })).toBeVisible()

  await page.goto('/shop', { waitUntil: 'load' })
  await expect(page.getByText(title)).toBeVisible()

  const auth = { Authorization: `Bearer ${await token(page)}` }
  const list = await page.request.get(`/api/v1/admin/shop-links?q=${encodeURIComponent(title)}`, {
    headers: auth,
  })
  const id = (await list.json()).items[0].id
  expect(
    (await page.request.delete(`/api/v1/admin/shop-links/${id}`, { headers: auth })).status(),
  ).toBe(204)
})

test('an admin adds a breed photo with its permission; the breed page shows it with the credit', async ({
  page,
}) => {
  await signIn(page)
  await page.goto('/admin', { waitUntil: 'load' })
  await page.getByRole('button', { name: 'Content' }).click()
  await page.getByRole('button', { name: 'Breeds', exact: true }).click()
  await page.getByRole('searchbox', { name: 'Search by title' }).fill('Indie')
  await page.getByRole('button', { name: 'Photos' }).first().click()
  const panel = page.getByRole('region', { name: /^Photos of/ })

  await panel.getByLabel('Photo', { exact: true }).setInputFiles(PHOTO)
  await panel.getByLabel(/^What the photo shows/).fill('E2E: a brown Indie resting')
  await panel.getByLabel(/^Credit shown/).fill('E2E NGO')
  await panel.getByLabel(/^Permission given by/).fill('E2E NGO (test)')
  await panel.getByLabel('Date of the written permission').fill('2026-12-20')
  await panel.getByLabel(/^Where the written permission is kept/).fill('Test run, nothing kept')
  await panel.getByRole('button', { name: 'Add photo' }).click()
  await expect(panel.getByText(/Permission: E2E NGO \(test\), 2026-12-20/)).toBeVisible()

  await page.goto('/breeds/indie', { waitUntil: 'load' })
  const picture = page.getByRole('img', { name: 'E2E: a brown Indie resting' })
  await expect(picture).toBeVisible()
  expect(await picture.evaluate((img: HTMLImageElement) => img.naturalWidth)).toBe(1600)
  await expect(page.getByText('Photo: E2E NGO')).toBeVisible()
  const address = await picture.getAttribute('src')

  await page.goto('/admin', { waitUntil: 'load' })
  await page.getByRole('button', { name: 'Content' }).click()
  await page.getByRole('button', { name: 'Breeds', exact: true }).click()
  await page.getByRole('searchbox', { name: 'Search by title' }).fill('Indie')
  await page.getByRole('button', { name: 'Photos' }).first().click()
  const again = page.getByRole('region', { name: /^Photos of/ })
  await again.locator('li', { hasText: 'E2E NGO' }).getByRole('button', { name: 'Remove' }).click()
  await expect(again.getByText('E2E NGO')).toHaveCount(0)
  expect((await page.request.get(address!)).status()).toBe(404)
})
