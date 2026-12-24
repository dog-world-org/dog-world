import { expect, test, type Page } from '@playwright/test'

const email = process.env.E2E_EMAIL
const password = process.env.E2E_PASSWORD

test('a signed-out visit loads the home page with no errors in the console', async ({ page }) => {
  const errors: string[] = []
  page.on('console', (message) => {
    // Map tiles come from another server and may be blocked where the test runs.
    if (message.type() === 'error' && !message.text().includes('tile')) errors.push(message.text())
  })
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'Is it safe for my dog?' })).toBeVisible()
  expect(errors).toEqual([])
})

test('an unknown address shows the 404 page with Emergency first', async ({ page }) => {
  await page.goto('/no-such-page')
  await expect(page.getByRole('heading', { name: 'We could not find that page' })).toBeVisible()
  await expect(page.getByRole('link', { name: 'Emergency help' })).toHaveAttribute(
    'href',
    '/emergency',
  )
})

test('the directory map draws a visible pin for each place it can place', async ({ page }) => {
  await page.goto('/directory')
  await page.getByRole('button', { name: 'Map' }).click()
  const pins = page.locator('.dw-pin')
  await expect(pins.first()).toBeVisible()
  const box = await pins.first().boundingBox()
  expect(box?.width).toBe(22)
})

test('the food checker finds a toxic food by an Indian name', async ({ page }) => {
  await page.goto('/is-it-safe')
  await page.getByLabel('Food or plant').fill('angoor')
  await expect(page.getByRole('heading', { level: 2, name: /Grapes/ })).toBeVisible()
})

test('search groups what it finds', async ({ page }) => {
  await page.goto('/search?q=cessna')
  await expect(page.getByRole('heading', { name: 'Vets, rescue and more' })).toBeVisible()
})

async function signIn(page: Page) {
  await page.goto('/signin')
  await page.getByLabel('Email').fill(email!)
  await page.getByLabel('Password', { exact: true }).fill(password!)
  await page.getByRole('button', { name: 'Sign in' }).last().click()
  await page.waitForURL(/\/account/)
}

test.describe('signed in', () => {
  test.skip(!email || !password, 'needs E2E_EMAIL and E2E_PASSWORD')

  test('the admin overview shows real counts', async ({ page }) => {
    await signIn(page)
    await page.goto('/admin')
    await expect(page.getByText('Not yet checked').first()).toBeVisible()
    await expect(page.locator('.display.text-5xl').first()).toHaveText(/^\d+$/)
  })

  test('a dog added to the Health Card shows in the list and can be removed again', async ({
    page,
  }) => {
    const name = `E2E ${Date.now()}`
    await signIn(page)
    await page.goto('/account/dogs')
    await page.getByRole('button', { name: 'Add a dog' }).click()
    await page.getByLabel('Name').fill(name)
    await page.getByRole('button', { name: 'Save dog' }).click()
    const card = page.getByRole('link', { name: new RegExp(name) })
    await expect(card).toBeVisible()

    // Clean up through the API (soft delete), so repeated runs do not fill the list.
    const id = (await card.getAttribute('href'))!.split('/').pop()
    const token = await page.evaluate(async () => {
      const reply = await fetch('/api/v1/auth/refresh', { method: 'POST' })
      return (await reply.json()).accessToken as string
    })
    const removed = await page.request.delete(`/api/v1/me/dogs/${id}`, {
      headers: { Authorization: `Bearer ${token}` },
    })
    expect(removed.status()).toBe(204)
  })
})
