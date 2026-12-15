/**
 * Shop: links to products sold by partner stores. UI-first sample with generic products and
 * rough prices; links go to the stores' home pages until real affiliate links exist (PENDING 13).
 */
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
}

export const CATEGORIES: ShopCategory[] = ['food', 'health', 'walk', 'home', 'play']

const SUPERTAILS = 'https://supertails.com'
const AMAZON = 'https://www.amazon.in'

export const LINKS: ShopLink[] = [
  {
    id: 1,
    title: 'Adult dog food, chicken and rice, 3 kg',
    category: 'food',
    partner: 'Supertails',
    url: SUPERTAILS,
    priceText: 'about ₹1,200',
    why: 'A complete food for adult dogs of medium size.',
    tone: '#f3e3c3',
  },
  {
    id: 2,
    title: 'Puppy starter food, 1.2 kg',
    category: 'food',
    partner: 'Supertails',
    url: SUPERTAILS,
    priceText: 'about ₹650',
    why: 'For puppies up to 12 months.',
    tone: '#f6e9cf',
  },
  {
    id: 3,
    title: 'Tick and flea comb',
    category: 'health',
    partner: 'Amazon',
    url: AMAZON,
    priceText: 'about ₹250',
    why: 'Check for ticks after every walk.',
    tone: '#dceee9',
  },
  {
    id: 4,
    title: 'Tick remover tool, set of 2',
    category: 'health',
    partner: 'Amazon',
    url: AMAZON,
    priceText: 'about ₹300',
    why: 'Removes ticks whole, without squeezing.',
    tone: '#e3f1ed',
  },
  {
    id: 5,
    title: 'First aid kit for dogs',
    category: 'health',
    partner: 'Supertails',
    url: SUPERTAILS,
    priceText: 'about ₹900',
    why: 'Gauze, bandage, antiseptic and a cone for the car or home.',
    tone: '#fde4e4',
  },
  {
    id: 6,
    title: 'Reflective collar',
    category: 'walk',
    partner: 'Amazon',
    url: AMAZON,
    priceText: 'about ₹350',
    why: 'Helps drivers see dogs at night. Many feeders use them for street dogs.',
    tone: '#fdf0c8',
  },
  {
    id: 7,
    title: 'Padded harness',
    category: 'walk',
    partner: 'Supertails',
    url: SUPERTAILS,
    priceText: 'about ₹800',
    why: 'Gentler on the neck than a collar for dogs who pull.',
    tone: '#e7ecf3',
  },
  {
    id: 8,
    title: 'Steel bowls, non-tip, set of 2',
    category: 'home',
    partner: 'Amazon',
    url: AMAZON,
    priceText: 'about ₹450',
    why: 'Easy to clean, hard to knock over. Good for feeding spots.',
    tone: '#e9eef0',
  },
  {
    id: 9,
    title: 'Cooling mat',
    category: 'home',
    partner: 'Amazon',
    url: AMAZON,
    priceText: 'about ₹1,100',
    why: 'For hot afternoons, especially for thick-coated dogs.',
    tone: '#dcecf7',
  },
  {
    id: 10,
    title: 'Rubber chew toy',
    category: 'play',
    partner: 'Supertails',
    url: SUPERTAILS,
    priceText: 'about ₹400',
    why: 'Fill it with food to keep a dog busy.',
    tone: '#f8e1d3',
  },
]

export async function loadShop(): Promise<ShopLink[]> {
  return LINKS
}
