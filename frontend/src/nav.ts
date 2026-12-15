import {
  BookOpen,
  CircleQuestionMark,
  HandHeart,
  HeartPulse,
  IdCard,
  MapPinned,
  PawPrint,
  Salad,
  Scale,
  Scissors,
  ShoppingBag,
  Siren,
  Stethoscope,
  House,
  type LucideIcon,
} from 'lucide-react'

/**
 * Every section of the site, in one place. The header menu, the "More" sheet, the footer and the
 * home page hubs are all built from this list, so a new page is added here once.
 * Labels and descriptions are i18n keys: `nav.<id>.label` and `nav.<id>.about`.
 */
export type Section = { id: string; path: string; icon: LucideIcon; group: GroupId }

export type GroupId = 'help' | 'care' | 'street' | 'give'

export const SECTIONS: Section[] = [
  { id: 'emergency', path: '/emergency', icon: Siren, group: 'help' },
  { id: 'firstAid', path: '/first-aid', icon: HeartPulse, group: 'help' },
  { id: 'directory', path: '/directory', icon: Stethoscope, group: 'help' },
  { id: 'homeVet', path: '/home-vet', icon: House, group: 'help' },
  { id: 'legal', path: '/legal-help', icon: Scale, group: 'help' },
  { id: 'healthCard', path: '/account/dogs', icon: IdCard, group: 'care' },
  { id: 'foodChecker', path: '/is-it-safe', icon: Salad, group: 'care' },
  { id: 'breeds', path: '/breeds', icon: PawPrint, group: 'care' },
  { id: 'grooming', path: '/grooming', icon: Scissors, group: 'care' },
  { id: 'shop', path: '/shop', icon: ShoppingBag, group: 'care' },
  { id: 'streetDogs', path: '/street-dogs', icon: BookOpen, group: 'street' },
  { id: 'feedingSpots', path: '/street-dogs/feeding-spots', icon: MapPinned, group: 'street' },
  { id: 'faq', path: '/faq', icon: CircleQuestionMark, group: 'street' },
  { id: 'support', path: '/support', icon: HandHeart, group: 'give' },
]

export const GROUPS: GroupId[] = ['help', 'care', 'street', 'give']

export const section = (id: string) => {
  const found = SECTIONS.find((item) => item.id === id)
  if (!found) throw new Error(`No section ${id}`)
  return found
}

/**
 * The people Dog World serves, and what each of them looks for first. The home page shows the
 * hub of the role a visitor picks, in this order.
 */
export const ROLES = {
  parent: [
    'healthCard',
    'firstAid',
    'foodChecker',
    'directory',
    'breeds',
    'homeVet',
    'grooming',
    'shop',
  ],
  rescuer: ['emergency', 'firstAid', 'directory', 'legal', 'support', 'faq'],
  feeder: ['feedingSpots', 'streetDogs', 'faq', 'legal', 'foodChecker', 'firstAid'],
  fosterer: ['healthCard', 'firstAid', 'foodChecker', 'directory', 'homeVet', 'shop', 'support'],
  activist: ['streetDogs', 'legal', 'faq', 'support', 'directory'],
} as const

export type Role = keyof typeof ROLES

export const ROLE_IDS = Object.keys(ROLES) as Role[]

const ROLE_KEY = 'dogworld.role'

/** The role picked last time on this device. Not personal data: it stays in the browser. */
export function savedRole(): Role {
  const value = localStorage.getItem(ROLE_KEY)
  return value && value in ROLES ? (value as Role) : 'parent'
}

export function saveRole(role: Role) {
  localStorage.setItem(ROLE_KEY, role)
}
