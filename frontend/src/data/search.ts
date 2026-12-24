import { getJson } from '../api'

/** One result of GET /api/v1/search (PostgreSQL full-text search over all public content). */
export type Result = {
  type: string
  slug: string
  title: string
  snippet: string | null
  /** Where it opens in the app, such as /first-aid/poisoning. */
  url: string
}

export async function search(words: string): Promise<Result[]> {
  if (!words.trim()) return []
  return getJson(`/api/v1/search?q=${encodeURIComponent(words.trim())}`)
}

/** Results grouped as the page shows them. */
export function groupResults(results: Result[]) {
  const group = (type: string) => {
    if (type === 'FIRST_AID') return 'firstAid'
    if (type === 'FOOD') return 'foods'
    if (type === 'BREED') return 'breeds'
    if (['LAW_GUIDE', 'FAQ', 'LEGAL_FAQ'].includes(type)) return 'guides'
    return 'places'
  }
  const groups: Record<'firstAid' | 'foods' | 'breeds' | 'guides' | 'places', Result[]> = {
    firstAid: [],
    foods: [],
    breeds: [],
    guides: [],
    places: [],
  }
  for (const result of results) groups[group(result.type)].push(result)
  return groups
}
