import { defineConfig } from '@playwright/test'

// End-to-end tests go in ./e2e. Run the app first, then `npm run e2e`.
export default defineConfig({
  testDir: './e2e',
  use: { baseURL: 'http://localhost:8080' },
})
