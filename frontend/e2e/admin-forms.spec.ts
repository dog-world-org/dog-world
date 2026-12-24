import { expect, test, type Page } from '@playwright/test'

const email = process.env.E2E_EMAIL
const password = process.env.E2E_PASSWORD

test.skip(!email || !password, 'needs E2E_EMAIL and E2E_PASSWORD of an OWNER or ADMIN')

async function signIn(page: Page) {
  await page.goto('/signin')
  await page.getByLabel('Email').fill(email!)
  await page.getByLabel('Password', { exact: true }).fill(password!)
  await page.getByRole('button', { name: 'Sign in' }).last().click()
  await page.waitForURL(/\/account/)
}

/** Marks a test entry deleted again (soft delete), so runs do not pile up. */
async function remove(page: Page, path: string) {
  const token = await page.evaluate(async () => {
    const reply = await fetch('/api/v1/auth/refresh', { method: 'POST' })
    return (await reply.json()).accessToken as string
  })
  const reply = await page.request.delete(path, { headers: { Authorization: `Bearer ${token}` } })
  expect(reply.status()).toBe(204)
}

async function idOf(page: Page, kind: string, words: string) {
  const token = await page.evaluate(async () => {
    const reply = await fetch('/api/v1/auth/refresh', { method: 'POST' })
    return (await reply.json()).accessToken as string
  })
  const reply = await page.request.get(`/api/v1/admin/${kind}?q=${encodeURIComponent(words)}`, {
    headers: { Authorization: `Bearer ${token}` },
  })
  return (await reply.json()).items[0].id as number
}

test('an admin adds a place, the server stores it, and editing keeps it', async ({ page }) => {
  const name = `E2E Clinic ${Date.now()}`
  await signIn(page)
  await page.goto('/admin')
  await page.getByRole('button', { name: 'Places' }).first().click()
  await page.getByRole('button', { name: 'Add a place' }).click()
  await page.getByLabel('Type').selectOption('CLINIC')
  await page.getByLabel('Name', { exact: true }).fill(name)
  await page.getByLabel('Area', { exact: true }).fill('Indiranagar')
  await page.getByLabel('Latitude').fill('12.9719')
  await page.getByLabel('Longitude').fill('77.6412')
  await page.getByLabel('Phone numbers').fill('080 1234 5678')
  await page.getByLabel('Opening hours').fill('mon 09:00-13:00, 16:00-20:00')
  await page.getByLabel('Where this came from (link)').fill('https://example.org/clinic')
  await page.getByRole('button', { name: 'Save', exact: true }).click()
  await expect(page.getByRole('link', { name })).toBeVisible()

  await page
    .getByRole('listitem')
    .filter({ hasText: name })
    .getByRole('button', { name: 'Edit' })
    .click()
  await expect(page.getByLabel('Opening hours')).toHaveValue('mon 09:00-13:00, 16:00-20:00')
  await page.getByLabel('Area', { exact: true }).fill('HAL 2nd Stage')
  await page.getByRole('button', { name: 'Save', exact: true }).click()
  await expect(page.getByText('Clinic, HAL 2nd Stage')).toBeVisible()

  await remove(page, `/api/v1/admin/places/${await idOf(page, 'places', name)}`)
})

test('an admin adds a food, a breed and a guide', async ({ page }) => {
  const stamp = Date.now()
  await signIn(page)
  await page.goto('/admin')
  await page.getByRole('button', { name: 'Content' }).first().click()

  await page.getByRole('button', { name: 'Foods' }).click()
  await page.getByRole('button', { name: 'Add a food' }).click()
  await page.getByLabel('Name', { exact: true }).fill(`E2E food ${stamp}`)
  await page.getByLabel('Other names').fill('testfood')
  await page.getByLabel('Verdict').selectOption('TOXIC')
  await page.getByLabel('Why', { exact: true }).fill('Only a test.')
  await page.getByLabel('Sources').fill('Test source | https://example.org/food | 2026-12-24')
  await page.getByRole('button', { name: 'Save', exact: true }).click()
  await expect(page.getByText(`E2E food ${stamp}`)).toBeVisible()

  await page.getByRole('button', { name: 'Breeds' }).click()
  await page.getByRole('button', { name: 'Add a breed' }).click()
  await page.getByLabel('Name', { exact: true }).fill(`E2E breed ${stamp}`)
  await page.getByLabel('Weight from (kg)').fill('10')
  await page.getByLabel('Weight to (kg)').fill('20')
  await page.getByLabel('Lifespan from (years)').fill('10')
  await page.getByLabel('Lifespan to (years)').fill('14')
  await page.getByLabel('Health').fill('DISEASE | Test illness | Only a test')
  await page.getByRole('button', { name: 'Save', exact: true }).click()
  await expect(page.getByText(`E2E breed ${stamp}`)).toBeVisible()

  await page.getByRole('button', { name: 'Guides and pages' }).click()
  await page.getByRole('button', { name: 'Add a guide or page' }).click()
  await page.getByLabel('Title', { exact: true }).fill(`E2E guide ${stamp}`)
  await page.getByLabel('What to do, in order').fill('First step\nSecond step')
  await page.getByRole('button', { name: 'Save', exact: true }).click()
  await expect(page.getByText(`E2E guide ${stamp}`)).toBeVisible()

  await remove(page, `/api/v1/admin/foods/${await idOf(page, 'foods', `E2E food ${stamp}`)}`)
  await remove(page, `/api/v1/admin/breeds/${await idOf(page, 'breeds', `E2E breed ${stamp}`)}`)
  await remove(page, `/api/v1/admin/articles/${await idOf(page, 'articles', `E2E guide ${stamp}`)}`)
})
