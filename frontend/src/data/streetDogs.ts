import { getJson, type Source } from '../api'

/** The street dog law and feeder guide from GET /api/v1/street-dogs/guide. A lawyer has not reviewed it yet. */
export type GuidePart = {
  id: string
  title: string
  points: string[]
  lastReviewed: string
  sources: Source[]
}

export async function loadLawGuide(): Promise<GuidePart[]> {
  return getJson('/api/v1/street-dogs/guide')
}
