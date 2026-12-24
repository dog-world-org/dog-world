import { getJson, getOne, type Reviewer, type Source } from '../api'

/**
 * First aid guides from GET /api/v1/first-aid. A guide is shown on a live site only once a vet has
 * signed it off; on a development machine guides waiting for a vet can be shown too, marked
 * `inReview` (setting dogworld.content.preview-in-review).
 */
export type GuideSummary = {
  slug: string
  title: string
  summary: string
  urgent: boolean
  /** Searchable words a worried person might type, in English and common Indian words. */
  signs: string[]
  vetReviewPending: boolean
  inReview: boolean
}

export type Guide = GuideSummary & {
  redFlags: string[]
  steps: string[]
  donts: string[]
  canWait: string
  reviewer: Reviewer | null
  lastReviewed: string
  sources: Source[]
}

export async function loadGuides(): Promise<GuideSummary[]> {
  return getJson('/api/v1/first-aid')
}

export async function loadGuide(slug: string): Promise<Guide | null> {
  return getOne(`/api/v1/first-aid/${encodeURIComponent(slug)}`)
}

/** Every typed word must appear in the title, summary or signs. */
export function findGuides<T extends GuideSummary>(guides: T[], words: string): T[] {
  const terms = words.toLowerCase().split(/\s+/).filter(Boolean)
  if (terms.length === 0) return guides
  return guides.filter((guide) => {
    const text = [guide.title, guide.summary, ...guide.signs].join(' ').toLowerCase()
    return terms.every((term) => text.includes(term))
  })
}
