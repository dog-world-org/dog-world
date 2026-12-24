import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { createHash } from 'node:crypto'
import { readdirSync } from 'node:fs'
import type { Plugin } from 'vite'
import { defineConfig } from 'vitest/config'

/**
 * Builds the offline helper as /sw.js and writes into it the list of the app's own files, so it can keep
 * all of them after the first visit. The list changes with every build, and so does the helper.
 */
function offlinePlugin(): Plugin {
  let helper = ''
  return {
    name: 'dogworld-offline',
    apply: 'build',
    buildStart() {
      helper = this.emitFile({ type: 'chunk', id: 'src/offline/sw.ts', fileName: 'sw.js' })
    },
    generateBundle(_options, bundle) {
      const sw = bundle[this.getFileName(helper)]
      const files = Object.keys(bundle)
        .filter((name) => name !== 'sw.js' && !name.endsWith('.map') && name !== 'index.html')
        .concat(readdirSync('public'))
        .map((name) => `/${name}`)
        .sort()
      const version = createHash('sha256').update(files.join('\n')).digest('hex').slice(0, 12)
      if (sw?.type === 'chunk') {
        sw.code = sw.code
          .replaceAll('APP_FILES', JSON.stringify(files))
          .replaceAll('APP_VERSION', JSON.stringify(version))
      }
    },
  }
}

export default defineConfig({
  plugins: [react(), tailwindcss(), offlinePlugin()],
  server: {
    // In development the Spring Boot app answers the API calls.
    // Keep the Host header, so the server sees these calls as coming from its own site.
    proxy: { '/api': { target: 'http://localhost:8080', changeOrigin: false } },
  },
  test: {
    environment: 'jsdom',
    include: ['src/**/*.test.{ts,tsx}'],
    setupFiles: './src/test-setup.ts',
  },
})
