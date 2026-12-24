import { getJson } from '../api'

/**
 * Organisations people can give to directly, from GET /api/v1/ngos. Dog World never handles the
 * money: every button goes to the organisation's own page. Listed A to Z, never ranked. Until donation
 * pages are known, rescue groups are listed with their contacts (Rishi, 2026-12-24).
 */
export type Ngo = {
  slug: string
  name: string
  area: string | null
  does: string[]
  about: string | null
  website: string | null
  phones: string[]
  whatsapp: string | null
  donateUrl: string | null
  upi: string | null
  fcra: boolean
  verified: boolean
  sourceUrl: string | null
}

export async function loadNgos(): Promise<Ngo[]> {
  return getJson('/api/v1/ngos')
}
