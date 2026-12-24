import AxeBuilder from '@axe-core/playwright'
import { expect, test, type Page } from '@playwright/test'

const email = process.env.E2E_EMAIL
const password = process.env.E2E_PASSWORD

test.skip(!email || !password, 'needs E2E_EMAIL and E2E_PASSWORD of an OWNER or ADMIN')

/** Serious and critical WCAG 2.2 AA problems a machine can find on the page as it is now. */
async function problems(page: Page, where: string) {
  await page.waitForTimeout(600)
  const results = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'])
    .analyze()
  return results.violations
    .filter((violation) => ['serious', 'critical'].includes(violation.impact ?? ''))
    .map((v) => `${where}: ${v.id} ${v.nodes.map((node) => node.target).join(' | ')}`)
}

async function token(page: Page) {
  // The browser's own request context shares its cookies, so this is the same sign-in.
  const reply = await page.request.post('/api/v1/auth/refresh')
  return ((await reply.json()) as { accessToken: string }).accessToken
}

const HEALTH = {
  vaccinations: [],
  parasites: [],
  allergies: [],
  conditions: [],
  medicines: [],
  weights: [],
}

for (const colorScheme of ['light', 'dark'] as const) {
  test(`signed-in and admin pages (${colorScheme}) have no serious accessibility problems`, async ({
    page,
  }) => {
    test.setTimeout(120_000)
    await page.emulateMedia({ colorScheme })
    await page.goto('/signin')
    await page.getByLabel('Email').fill(email!)
    await page.getByLabel('Password', { exact: true }).fill(password!)
    await page.getByRole('button', { name: 'Sign in' }).last().click()
    await page.waitForURL(/\/account/)
    const found: string[] = []
    found.push(...(await problems(page, '/account')))

    await page.goto('/account/dogs', { waitUntil: 'load' })
    await page.getByRole('button', { name: 'Add a dog' }).click()
    found.push(...(await problems(page, '/account/dogs (add form)')))

    // A dog to look at, marked deleted again at the end.
    const created = await page.request.post('/api/v1/me/dogs', {
      headers: { Authorization: `Bearer ${await token(page)}` },
      data: {
        name: `A11y ${colorScheme}`,
        breed: 'Indie',
        birthDateIsApprox: false,
        sterilised: true,
        colour: '',
        health: HEALTH,
      },
    })
    expect(created.status()).toBe(201)
    const id = ((await created.json()) as { id: number }).id
    try {
      await page.goto(`/account/dogs/${id}`, { waitUntil: 'load' })
      for (const tab of [
        'Overview',
        'Vaccines',
        'Deworming and ticks',
        'Health',
        'Weight',
        'Vet',
      ]) {
        await page.getByRole('tab', { name: tab }).click()
        found.push(...(await problems(page, `dog tab ${tab}`)))
      }
      await page.goto(`/account/dogs/${id}/card`, { waitUntil: 'load' })
      found.push(...(await problems(page, 'dog card')))
    } finally {
      await page.request.delete(`/api/v1/me/dogs/${id}`, {
        headers: { Authorization: `Bearer ${await token(page)}` },
      })
    }

    await page.goto('/admin', { waitUntil: 'load' })
    const sections = page.getByRole('navigation', { name: 'Admin sections' })
    for (const section of [
      'Overview',
      'Places',
      'Content',
      'Shop links',
      'Suggestions',
      'Users and roles',
      'Settings',
    ]) {
      await sections.getByRole('button', { name: section }).click()
      found.push(...(await problems(page, `admin ${section}`)))
    }
    await sections.getByRole('button', { name: 'Places' }).click()
    await page.getByRole('button', { name: 'Add a place' }).click()
    found.push(...(await problems(page, 'admin place form')))
    await sections.getByRole('button', { name: 'Content' }).click()
    await page.getByRole('button', { name: 'Breeds', exact: true }).click()
    await page.getByRole('button', { name: 'Photos' }).first().click()
    found.push(...(await problems(page, 'admin breed photos')))
    await page.getByRole('button', { name: 'Add a breed' }).click()
    found.push(...(await problems(page, 'admin breed form')))

    expect(found).toEqual([])
  })
}
