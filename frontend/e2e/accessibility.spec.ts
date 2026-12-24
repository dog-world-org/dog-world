import AxeBuilder from '@axe-core/playwright'
import { expect, test } from '@playwright/test'

// WCAG 2.2 AA checks that a machine can make (contrast, names, labels, landmarks). They do not
// replace a check with a screen reader.
const PAGES = [
  '/',
  '/emergency',
  '/first-aid',
  '/is-it-safe',
  '/breeds',
  '/breeds/indie',
  '/first-aid/poisoning',
  '/directory/cessna-domlur',
  '/faq',
  '/legal-help',
  '/home-vet',
  '/grooming',
  '/signup',
  '/reset',
  '/privacy',
  '/directory',
  '/street-dogs',
  '/street-dogs/feeding-spots',
  '/support',
  '/shop',
  '/search?q=tick',
  '/signin',
  '/no-such-page',
]

for (const path of PAGES)
  for (const colorScheme of ['light', 'dark'] as const) {
    test(`${path} (${colorScheme}) has no serious accessibility problems`, async ({ page }) => {
      await page.emulateMedia({ colorScheme })
      await page.goto(path)
      await page.waitForLoadState('load')
      await page.getByRole('main').waitFor()
      // Let the lists arrive from the server, so they are checked too.
      await page.waitForTimeout(1000)
      const results = await new AxeBuilder({ page })
        .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'])
        .analyze()
      const serious = results.violations
        .filter((violation) => ['serious', 'critical'].includes(violation.impact ?? ''))
        .map(
          (violation) =>
            `${violation.id}: ${violation.nodes.map((node) => node.target).join(' | ')}`,
        )
      expect(serious).toEqual([])
    })
  }
