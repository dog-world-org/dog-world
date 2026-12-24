import { expect, test } from '@playwright/test'

const email = process.env.E2E_EMAIL
const password = process.env.E2E_PASSWORD

test.skip(!email || !password, 'needs E2E_EMAIL and E2E_PASSWORD')

test('a signed-in person saves a breed and finds it in My account, then removes it', async ({
  page,
}) => {
  await page.goto('/signin')
  await page.getByLabel('Email').fill(email!)
  await page.getByLabel('Password', { exact: true }).fill(password!)
  await page.getByRole('button', { name: 'Sign in' }).click()
  await expect(page.getByRole('heading', { name: 'My account' })).toBeVisible()

  await page.goto('/breeds/indie', { waitUntil: 'load' })
  const title = (await page.getByRole('heading', { level: 1 }).textContent())!.trim()
  // Start from "not saved", whatever an earlier run left behind.
  await expect(page.getByRole('button', { name: /^Saved?$/ })).toBeEnabled()
  const savedAlready = page.getByRole('button', { name: 'Saved', exact: true })
  if (await savedAlready.isVisible()) await savedAlready.click()
  await page.getByRole('button', { name: 'Save', exact: true }).click()
  await expect(page.getByRole('button', { name: 'Saved', exact: true })).toBeVisible()

  await page.goto('/account', { waitUntil: 'load' })
  const saved = page.locator('section', { has: page.getByRole('heading', { name: 'Saved' }) })
  await expect(saved.getByRole('link', { name: title, exact: false })).toHaveAttribute(
    'href',
    '/breeds/indie',
  )
  await saved.getByRole('button', { name: `Remove ${title} from saved` }).click()
  await expect(saved.getByRole('link', { name: title, exact: false })).toHaveCount(0)
})
