import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { authFetch } from '../auth/session'
import { useAuth } from '../auth/useAuth'

/** Pages a signed-in person keeps for later, from /api/v1/me/saved (up to 200). */
export type SavedType = 'FIRST_AID' | 'FOOD' | 'BREED' | 'PLACE'
export type SavedItem = { type: SavedType; slug: string; title?: string }

export const MOST_SAVED = 200

export function loadSaved(): Promise<SavedItem[]> {
  return authFetch<SavedItem[]>('/api/v1/me/saved')
}

export function storeSaved(items: SavedItem[]): Promise<SavedItem[]> {
  return authFetch<SavedItem[]>('/api/v1/me/saved', 'PUT', { items })
}

/** Where a saved item opens. */
export function savedLink(item: SavedItem): string {
  switch (item.type) {
    case 'FIRST_AID':
      return `/first-aid/${item.slug}`
    case 'BREED':
      return `/breeds/${item.slug}`
    case 'PLACE':
      return `/directory/${item.slug}`
    case 'FOOD':
      return `/is-it-safe?q=${encodeURIComponent(item.title ?? item.slug)}`
  }
}

export function isSame(a: SavedItem, b: SavedItem): boolean {
  return a.type === b.type && a.slug === b.slug
}

/**
 * The saved list for the signed-in person, and a way to change it. Newest first: saving puts the
 * page at the top. Signed out, the list is empty and nothing is fetched.
 */
export function useSaved() {
  const { user } = useAuth()
  const client = useQueryClient()
  const key = ['saved', user?.id ?? 0]
  const saved = useQuery({ queryKey: key, queryFn: loadSaved, enabled: !!user })
  const change = useMutation({
    mutationFn: storeSaved,
    onSuccess: (items) => client.setQueryData(key, items),
  })
  const items = saved.data ?? []
  return {
    signedIn: !!user,
    query: saved,
    change,
    items,
    has: (item: SavedItem) => items.some((other) => isSame(other, item)),
    toggle: (item: SavedItem) =>
      change.mutate(
        items.some((other) => isSame(other, item))
          ? items.filter((other) => !isSame(other, item))
          : [item, ...items].slice(0, MOST_SAVED),
      ),
    remove: (item: SavedItem) => change.mutate(items.filter((other) => !isSame(other, item))),
  }
}
