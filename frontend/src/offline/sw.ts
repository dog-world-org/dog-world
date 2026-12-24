/*
 * The offline helper (service worker). After one visit it keeps the app's own files, the Emergency
 * contacts and the vet-reviewed first aid guides, so they open with no signal. Nothing personal is kept.
 * The build fills in APP_FILES and APP_VERSION (see offlinePlugin in vite.config.ts).
 */
import { FIRST_AID_LIST, guideAddresses, wayFor } from './rules'

declare const APP_FILES: string[]
declare const APP_VERSION: string

type WaitEvent = Event & { waitUntil(work: Promise<unknown>): void }
type FetchEvent = WaitEvent & { request: Request; respondWith(reply: Promise<Response>): void }
type Worker = {
  location: Location
  skipWaiting(): Promise<void>
  clients: { claim(): Promise<void> }
  addEventListener(type: 'install' | 'activate', listener: (event: WaitEvent) => void): void
  addEventListener(type: 'fetch', listener: (event: FetchEvent) => void): void
}

const worker = self as unknown as Worker
const APP_CACHE = `dogworld-app-${APP_VERSION}`
const DATA_CACHE = 'dogworld-data'
const files = new Set(APP_FILES)

worker.addEventListener('install', (event) => {
  event.waitUntil(
    (async () => {
      const app = await caches.open(APP_CACHE)
      await app.addAll(['/', ...APP_FILES])
      // Keep the no-signal data straight away, not only after the pages were opened.
      await Promise.all(
        ['/api/v1/emergency', '/api/v1/settings/public', FIRST_AID_LIST].map(refresh),
      )
      await worker.skipWaiting()
    })(),
  )
})

worker.addEventListener('activate', (event) => {
  event.waitUntil(
    (async () => {
      for (const name of await caches.keys()) {
        if (name.startsWith('dogworld-app-') && name !== APP_CACHE) await caches.delete(name)
      }
      await worker.clients.claim()
    })(),
  )
})

worker.addEventListener('fetch', (event) => {
  const way = wayFor(event.request, worker.location.origin, files)
  if (way === 'app-file') event.respondWith(appFile(event.request))
  else if (way === 'page') event.respondWith(page(event.request))
  else if (way === 'offline-data') event.respondWith(offlineData(event.request))
})

async function appFile(request: Request): Promise<Response> {
  return (await caches.match(request, { cacheName: APP_CACHE })) ?? fetch(request)
}

async function page(request: Request): Promise<Response> {
  try {
    return await fetch(request)
  } catch {
    // No signal: the app's page; the app then shows what it has kept.
    return (await caches.match('/', { cacheName: APP_CACHE })) ?? Response.error()
  }
}

async function offlineData(request: Request): Promise<Response> {
  try {
    return await refresh(request.url)
  } catch {
    const kept = await caches.match(request.url, { cacheName: DATA_CACHE })
    if (kept) return kept
    throw new Error('No signal and nothing kept for ' + request.url)
  }
}

/** Fetches public data and keeps a copy. For the first aid list, every guide on it is kept too. */
async function refresh(address: string): Promise<Response> {
  const reply = await fetch(address)
  const data = await caches.open(DATA_CACHE)
  if (reply.status === 404) await data.delete(address) // taken down: forget the old copy too
  if (!reply.ok) return reply
  await data.put(address, reply.clone())
  if (new URL(address, worker.location.origin).pathname === FIRST_AID_LIST) {
    await keepGuides(data, await reply.clone().json())
  }
  return reply
}

/**
 * Keeps each guide the list names, and drops kept guides the list no longer names (for example one that
 * was taken down), so an old copy never outlives the vet's review.
 */
async function keepGuides(data: Cache, list: unknown) {
  const wanted = guideAddresses(list)
  const wantedPaths = new Set(wanted)
  for (const kept of await data.keys()) {
    const path = new URL(kept.url).pathname
    if (path.startsWith(FIRST_AID_LIST + '/') && !wantedPaths.has(path)) await data.delete(kept)
  }
  await Promise.all(
    wanted.map(async (address) => {
      try {
        const guide = await fetch(address)
        if (guide.ok) await data.put(address, guide)
      } catch {
        // The next visit with a signal tries again.
      }
    }),
  )
}
