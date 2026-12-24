import { describe, expect, test } from 'vitest'
import { guideAddresses, wayFor } from './rules'

const ORIGIN = 'https://dogworld.in'
const FILES = new Set(['/assets/index-abc.js', '/icon-192.png'])

const request = (path: string, init: { method?: string; mode?: string; auth?: boolean } = {}) => ({
  method: init.method ?? 'GET',
  mode: init.mode ?? 'cors',
  url: path.startsWith('http') ? path : ORIGIN + path,
  headers: new Headers(init.auth ? { Authorization: 'Bearer x' } : {}),
})

describe('what the offline helper keeps', () => {
  test('emergency contacts, the first aid list and each guide are kept for no-signal use', () => {
    for (const path of [
      '/api/v1/emergency',
      '/api/v1/first-aid',
      '/api/v1/first-aid/heatstroke',
      '/api/v1/settings/public',
    ]) {
      expect(wayFor(request(path), ORIGIN, FILES), path).toBe('offline-data')
    }
  })

  test('nothing personal is ever kept: signed-in calls and other API calls go to the network only', () => {
    expect(wayFor(request('/api/v1/emergency', { auth: true }), ORIGIN, FILES)).toBe('network')
    expect(wayFor(request('/api/v1/me/dogs'), ORIGIN, FILES)).toBe('network')
    expect(wayFor(request('/api/v1/me/dogs/1/photo'), ORIGIN, FILES)).toBe('network')
    expect(wayFor(request('/api/v1/directory'), ORIGIN, FILES)).toBe('network')
    expect(wayFor(request('/api/v1/first-aid/a/b'), ORIGIN, FILES)).toBe('network')
    expect(wayFor(request('/api/v1/first-aid?q=x'), ORIGIN, FILES)).toBe('network')
  })

  test('sending data, and other sites, are never touched', () => {
    expect(wayFor(request('/api/v1/emergency', { method: 'POST' }), ORIGIN, FILES)).toBe('network')
    expect(wayFor(request('https://tile.openstreetmap.org/1/1/1.png'), ORIGIN, FILES)).toBe(
      'network',
    )
  })

  test('page addresses open the app, and its own files come from the kept copy', () => {
    expect(wayFor(request('/emergency', { mode: 'navigate' }), ORIGIN, FILES)).toBe('page')
    expect(wayFor(request('/assets/index-abc.js'), ORIGIN, FILES)).toBe('app-file')
    expect(wayFor(request('/assets/unknown.js'), ORIGIN, FILES)).toBe('network')
  })
})

describe('guides to keep', () => {
  test('come from the slugs on the first aid list, and odd values are ignored', () => {
    expect(
      guideAddresses([
        { slug: 'heatstroke' },
        { slug: '../me' },
        { slug: 7 },
        {},
        { slug: 'tick-fever' },
      ]),
    ).toEqual(['/api/v1/first-aid/heatstroke', '/api/v1/first-aid/tick-fever'])
    expect(guideAddresses({ items: [] })).toEqual([])
  })
})
