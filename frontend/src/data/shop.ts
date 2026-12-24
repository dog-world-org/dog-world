import { getJson } from '../api'

/** Shop: links to products sold by partner stores, from GET /api/v1/shop-links. */
export type ShopCategory = 'food' | 'health' | 'walk' | 'home' | 'play'

export type ShopLink = {
  id: number
  title: string
  category: ShopCategory
  partner: string
  url: string
  priceText: string
  why: string
  tone: string
  lastChecked: string | null
}

export const CATEGORIES: ShopCategory[] = ['food', 'health', 'walk', 'home', 'play']

type ShopLinkReply = Omit<ShopLink, 'category'> & { category: string }

export async function loadShop(): Promise<ShopLink[]> {
  const links = await getJson<ShopLinkReply[]>('/api/v1/shop-links')
  return links.map((link) => ({ ...link, category: link.category.toLowerCase() as ShopCategory }))
}
