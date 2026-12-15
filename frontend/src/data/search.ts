import { BREEDS } from './breeds'
import { findGuides, GUIDES } from './firstAid'
import { findFoods, FOODS } from './foods'
import places from './sample/places.json'

/**
 * Search across first aid, foods, breeds and the directory. UI-first: searches the sample data in
 * the browser; GET /api/v1/search?q= replaces it with Postgres full-text search (PENDING 13).
 */
export type Results = {
  firstAid: { slug: string; title: string; summary: string }[]
  foods: { slug: string; name: string; verdict: string }[]
  breeds: { slug: string; name: string; tagline: string }[]
  places: { slug: string; name: string; area: string | null }[]
}

export async function search(words: string): Promise<Results> {
  const term = words.trim().toLowerCase()
  const has = (...texts: (string | null)[]) =>
    texts.some((text) => text?.toLowerCase().includes(term))
  return {
    firstAid: findGuides(GUIDES, term).map(({ slug, title, summary }) => ({
      slug,
      title,
      summary,
    })),
    foods: findFoods(FOODS, term).map(({ slug, name, verdict }) => ({ slug, name, verdict })),
    breeds: BREEDS.filter((breed) => has(breed.name, breed.tagline)).map(
      ({ slug, name, tagline }) => ({ slug, name, tagline }),
    ),
    places: places
      .filter((place) => has(place.name, place.area))
      .map(({ slug, name, area }) => ({ slug, name, area })),
  }
}
