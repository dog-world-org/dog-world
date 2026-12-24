import { defineConfig } from '@playwright/test'

// End-to-end tests of the running app (jar + database). Start the app first, then `npm run e2e`.
// The sign-in tests need E2E_EMAIL and E2E_PASSWORD (for example the first OWNER on a dev database).
// PW_CHROMIUM can point at a Chromium that is already installed.
export default defineConfig({
  testDir: './e2e',
  workers: 1,
  use: {
    baseURL: process.env.E2E_URL ?? 'http://localhost:8080',
    launchOptions: process.env.PW_CHROMIUM ? { executablePath: process.env.PW_CHROMIUM } : {},
    trace: 'off',
  },
})
