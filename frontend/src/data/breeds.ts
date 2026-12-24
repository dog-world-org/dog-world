import { getJson, getOne, type Reviewer, type Source } from '../api'

/** Breeds from GET /api/v1/breeds, Indian breeds first. Weights and lifespans are typical ranges. */
export type Level = 'low' | 'medium' | 'high'
export type Size = 'small' | 'medium' | 'large'

/** null when nobody knows (some rare Indian breeds). */
export type Range = { min: number; max: number } | null

export type BreedSummary = {
  slug: string
  name: string
  indian: boolean
  size: Size
  energy: Level
  coat: 'short' | 'medium' | 'long'
  /** How well the breed copes with Indian heat. */
  heat: Level
  apartment: boolean
  weightKg: Range
  lifespanYears: Range
  tagline: string
  /** A plain colour for the card's picture area until real photos are uploaded. */
  tone: string
}

export type HealthItem = { kind: 'DISEASE' | 'ALLERGY' | 'FOOD'; name: string; note: string }

export type Breed = BreedSummary & {
  aliases: string[]
  origin: string
  overview: string
  health: HealthItem[]
  food: string
  care: string
  india: string
  /** Real dogs, shared by partner NGOs with written permission. */
  photos: { url: string; alt: string; credit: string }[]
  reviewer: Reviewer | null
  sources: Source[]
  inReview: boolean
}

export async function loadBreeds(): Promise<BreedSummary[]> {
  return getJson('/api/v1/breeds')
}

export async function loadBreed(slug: string): Promise<Breed | null> {
  return getOne(`/api/v1/breeds/${encodeURIComponent(slug)}`)
}

/** "15–30" or null when the range is not known. */
export function rangeText(range: Range): string | null {
  if (!range || range.min == null || range.max == null) return null
  return range.min === range.max ? `${range.min}` : `${range.min}–${range.max}`
}

export type BreedFilters = { size?: Size; heat?: boolean; apartment?: boolean; indian?: boolean }

/** Keeps the server's order (the Indie first, then other Indian breeds, then the rest). */
export function filterBreeds(breeds: BreedSummary[], filters: BreedFilters): BreedSummary[] {
  return breeds
    .filter((breed) => !filters.size || breed.size === filters.size)
    .filter((breed) => !filters.heat || breed.heat === 'high')
    .filter((breed) => !filters.apartment || breed.apartment)
    .filter((breed) => !filters.indian || breed.indian)
}
