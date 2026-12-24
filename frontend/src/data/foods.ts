import { getJson, type Reviewer, type Source } from '../api'

/** "Is it safe?" foods from GET /api/v1/foods: the whole list (about 60), filtered as the person types. */
export type Verdict = 'SAFE' | 'CAUTION' | 'TOXIC'

export type Food = {
  slug: string
  name: string
  /** Other names, Hindi and Kannada words people use at home. */
  aliases: string[]
  verdict: Verdict
  why: string
  symptoms: string | null
  whatToDo: string | null
  /** A first aid guide to open when it was eaten. */
  guide: string | null
  reviewer: Reviewer | null
  sources: Source[]
  inReview: boolean
}

export async function loadFoods(): Promise<Food[]> {
  return getJson('/api/v1/foods')
}

/** Foods whose name or other name has a word starting with what was typed. */
export function findFoods(foods: Food[], words: string): Food[] {
  const term = words.trim().toLowerCase()
  if (!term) return []
  return foods.filter((food) =>
    [food.name, ...food.aliases].some(
      (name) =>
        name
          .toLowerCase()
          .split(/[\s(),-]+/)
          .some((word) => word.startsWith(term)) || name.toLowerCase().startsWith(term),
    ),
  )
}
