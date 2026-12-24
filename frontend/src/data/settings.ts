import { useQuery } from '@tanstack/react-query'
import { getJson } from '../api'

/** Settings anyone may read, from GET /api/v1/settings/public (map tiles, cities, home notice). */
export type PublicSettings = {
  cities: string[]
  defaultCity: string
  mapTileUrl: string
  mapAttribution: string
  homeNotice: { text?: string; tone?: 'info' | 'warn' } | null
  grievanceOfficer: { name?: string; email?: string; response_days?: number } | null
}

export function loadPublicSettings(): Promise<PublicSettings> {
  return getJson('/api/v1/settings/public')
}

/** Read once per visit: these change rarely. */
export function usePublicSettings() {
  return useQuery({
    queryKey: ['public-settings'],
    queryFn: loadPublicSettings,
    staleTime: Infinity,
  })
}
