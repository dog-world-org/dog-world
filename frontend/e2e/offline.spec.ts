import { expect, test } from '@playwright/test'

test('after one visit, Emergency and first aid open with no signal', async ({ page, context }) => {
  await page.goto('/', { waitUntil: 'load' })
  // Wait until the offline helper is running and has kept the first aid guides.
  await page.evaluate(async () => {
    await navigator.serviceWorker.ready
    for (let i = 0; i < 50; i++) {
      const data = await caches.open('dogworld-data')
      if ((await data.keys()).some((r) => /first-aid\/./.test(r.url))) return
      await new Promise((done) => setTimeout(done, 200))
    }
    throw new Error('first aid guides were not kept')
  })
  const guide = await page.evaluate(async () => {
    const list = await (await fetch('/api/v1/first-aid')).json()
    return list[0] as { slug: string; title: string }
  })

  await context.setOffline(true)

  await page.goto('/emergency')
  await expect(page.getByText('No signal.')).toBeVisible()
  await expect(page.getByRole('link', { name: /Call/ }).first()).toBeVisible()

  await page.goto(`/first-aid/${guide.slug}`)
  await expect(page.getByRole('heading', { level: 1, name: guide.title })).toBeVisible()

  // A page that needs the network says so instead of showing an old copy.
  await page.goto('/directory')
  await expect(page.getByText('No signal.')).toBeVisible()
  await context.setOffline(false)
})

test('the site can be added to the home screen', async ({ page }) => {
  await page.goto('/', { waitUntil: 'load' })
  const manifest = await page.request.get('/manifest.webmanifest')
  expect(manifest.ok()).toBe(true)
  const body = await manifest.json()
  expect(body.display).toBe('standalone')
  expect(body.icons.map((icon: { sizes: string }) => icon.sizes)).toEqual(['192x192', '512x512'])
  for (const icon of body.icons) expect((await page.request.get(icon.src)).ok()).toBe(true)
})
