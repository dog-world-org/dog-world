import { getJson } from '../api'

/**
 * Feeding spots approved by the city (GBA in Bengaluru), from GET /api/v1/feeding-spots. Only spots
 * from an official list are ever returned (Plan.md, decision 2026-12-13); until that list is entered
 * the page says so.
 */
export type FeedingSpot = {
  slug: string
  name: string
  ward: string | null
  area: string | null
  landmark: string | null
  times: string | null
  approvedBy: string
  sourceUrl: string
  sourceDate: string | null
  latitude: number | null
  longitude: number | null
}

export async function loadSpots(): Promise<FeedingSpot[]> {
  return getJson('/api/v1/feeding-spots')
}
