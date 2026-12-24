/*
 * What the offline helper (the service worker) does with each request. Kept apart from the worker so it
 * can be tested. Rishi, 2026-12-24: Emergency contacts and first aid must open with no signal.
 */

/** Data that is kept for no-signal use. All of it is public; first aid holds only vet-reviewed guides. */
const OFFLINE_DATA = [
  /^\/api\/v1\/emergency$/,
  /^\/api\/v1\/first-aid$/,
  /^\/api\/v1\/first-aid\/[a-z0-9-]+$/,
  /^\/api\/v1\/settings\/public$/,
]

export const FIRST_AID_LIST = '/api/v1/first-aid'

export type Way =
  /** A file of the app itself (script, style, icon): from the saved copy, it never changes. */
  | 'app-file'
  /** Emergency contacts and first aid: from the network, the saved copy when there is no signal. */
  | 'offline-data'
  /** A page address such as /emergency: the app's page, the saved one when there is no signal. */
  | 'page'
  /** Everything else, including anything personal: the network only, never saved. */
  | 'network'

type RequestLike = { method: string; mode: string; url: string; headers: Headers }

export function wayFor(request: RequestLike, origin: string, appFiles: Set<string>): Way {
  const url = new URL(request.url)
  if (request.method !== 'GET' || url.origin !== origin) return 'network'
  // A signed-in call may carry personal data (Health Card, saved items): never keep it.
  if (request.headers.has('Authorization')) return 'network'
  if (OFFLINE_DATA.some((pattern) => pattern.test(url.pathname)) && !url.search)
    return 'offline-data'
  if (url.pathname.startsWith('/api/') || url.pathname.startsWith('/actuator/')) return 'network'
  if (request.mode === 'navigate') return 'page'
  if (appFiles.has(url.pathname)) return 'app-file'
  return 'network'
}

/** The guide addresses to keep, from the first aid list the server sent. */
export function guideAddresses(list: unknown): string[] {
  if (!Array.isArray(list)) return []
  return list
    .map((guide) => (guide as { slug?: unknown }).slug)
    .filter((slug): slug is string => typeof slug === 'string' && /^[a-z0-9-]+$/.test(slug))
    .map((slug) => `${FIRST_AID_LIST}/${slug}`)
}
