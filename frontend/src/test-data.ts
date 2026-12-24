import type { BreedSummary, Breed } from './data/breeds'
import type { Place } from './data/directory'
import type { GuideSummary, Guide } from './data/firstAid'
import type { Food } from './data/foods'

/** Small, realistic server replies for tests, in the shapes the API sends. */

export const guide = (overrides: Partial<Guide>): Guide => ({
  slug: 'heatstroke',
  title: 'Heatstroke',
  summary: 'Heavy panting, drooling, collapse in the heat.',
  urgent: true,
  signs: ['panting', 'hot', 'collapse'],
  vetReviewPending: true,
  inReview: true,
  redFlags: ['Collapse', 'Vomiting'],
  steps: ['Move to shade', 'Cool with tap water', 'Offer small sips', 'Go to a vet'],
  donts: ['No ice water'],
  canWait: 'Mild panting that settles in shade.',
  reviewer: null,
  lastReviewed: '2026-12-24',
  sources: [{ url: 'https://www.example.org/heat', title: 'Heat guide', date: null }],
  ...overrides,
})

export const summary = ({
  slug,
  title,
  summary,
  urgent,
  signs,
  vetReviewPending,
  inReview,
}: Guide): GuideSummary => ({ slug, title, summary, urgent, signs, vetReviewPending, inReview })

export const GUIDES: Guide[] = [
  guide({}),
  guide({
    slug: 'poisoning',
    title: 'Poisoning',
    summary: 'Ate chocolate, rat poison, grapes or medicine.',
    signs: ['ate', 'chocolate', 'poison', 'grapes'],
  }),
  guide({
    slug: 'tick-fever',
    title: 'Tick fever signs',
    summary: 'Weakness, pale gums and fever after ticks.',
    urgent: false,
    signs: ['tick', 'fever', 'pale gums'],
  }),
]

export const food = (overrides: Partial<Food>): Food => ({
  slug: 'rice',
  name: 'Rice',
  aliases: ['chawal'],
  verdict: 'SAFE',
  why: 'Plain cooked rice is easy to digest.',
  symptoms: null,
  whatToDo: null,
  guide: null,
  reviewer: null,
  sources: [],
  inReview: false,
  ...overrides,
})

export const FOODS: Food[] = [
  food({}),
  food({
    slug: 'onion',
    name: 'Onion and garlic',
    aliases: ['pyaaz', 'eerulli'],
    verdict: 'TOXIC',
    why: 'Damages red blood cells.',
    guide: 'poisoning',
  }),
  food({
    slug: 'grapes',
    name: 'Grapes and raisins',
    aliases: ['angoor', 'kishmish'],
    verdict: 'TOXIC',
    why: 'Can cause sudden kidney failure.',
    guide: 'poisoning',
  }),
  food({
    slug: 'xylitol',
    name: 'Sugar-free gum (xylitol)',
    aliases: ['xylitol'],
    verdict: 'TOXIC',
    why: 'Causes a fast drop in blood sugar.',
    guide: 'poisoning',
  }),
  food({
    slug: 'curd',
    name: 'Curd',
    aliases: ['dahi'],
    verdict: 'CAUTION',
    why: 'Small amounts.',
  }),
]

export const breed = (overrides: Partial<Breed>): Breed => ({
  slug: 'indie',
  name: 'Indie (Indian pariah dog)',
  indian: true,
  size: 'medium',
  energy: 'medium',
  coat: 'short',
  heat: 'high',
  apartment: true,
  weightKg: { min: 15, max: 30 },
  lifespanYears: { min: 13, max: 16 },
  tagline: 'Hardy, clever and made for India.',
  tone: '#d6a574',
  aliases: ['desi'],
  origin: 'India',
  overview: 'An ancient landrace.',
  health: [{ kind: 'DISEASE', name: 'Tick fever', note: 'Check for ticks.' }],
  food: 'Home food works.',
  care: 'Daily walks.',
  india: 'Suits the climate.',
  photos: [],
  reviewer: null,
  sources: [],
  inReview: false,
  ...overrides,
})

export const BREEDS: Breed[] = [
  breed({}),
  breed({
    slug: 'labrador',
    name: 'Labrador Retriever',
    indian: false,
    size: 'large',
    heat: 'low',
    apartment: false,
    health: [{ kind: 'DISEASE', name: 'Hip and elbow dysplasia', note: 'Keep lean.' }],
  }),
  breed({ slug: 'husky', name: 'Siberian Husky', indian: false, size: 'large', heat: 'low' }),
  breed({ slug: 'beagle', name: 'Beagle', indian: false, size: 'small', heat: 'medium' }),
]

export const breedSummary = (b: Breed): BreedSummary => ({
  slug: b.slug,
  name: b.name,
  indian: b.indian,
  size: b.size,
  energy: b.energy,
  coat: b.coat,
  heat: b.heat,
  apartment: b.apartment,
  weightKg: b.weightKg,
  lifespanYears: b.lifespanYears,
  tagline: b.tagline,
  tone: b.tone,
})

export const place = (overrides: Partial<Place>): Place => ({
  slug: 'cessna-domlur',
  type: 'HOSPITAL',
  name: 'Cessna Lifeline Veterinary Hospital',
  area: 'Domlur',
  address: '148, Amarjyothi Layout, Domlur',
  latitude: 12.96,
  longitude: 77.64,
  phones: ['+91 76763 65365'],
  whatsapp: null,
  website: 'https://cessnalifeline.com',
  hours: {},
  is24x7: true,
  note: null,
  verified: false,
  verifiedAt: null,
  sourceUrl: 'https://cessnalifeline.com',
  sourceDate: '2026-12-13',
  locationApprox: true,
  ...overrides,
})

export const PLACES: Place[] = [
  place({}),
  place({
    slug: 'open-clinic',
    name: 'Open Clinic',
    type: 'CLINIC',
    is24x7: false,
    hours: {
      sun: [['00:00', '24:00']],
      mon: [['00:00', '24:00']],
      tue: [['00:00', '24:00']],
      wed: [['00:00', '24:00']],
      thu: [['00:00', '24:00']],
      fri: [['00:00', '24:00']],
      sat: [['00:00', '24:00']],
    },
  }),
  place({
    slug: 'closed-clinic',
    name: 'Closed Clinic',
    is24x7: false,
    hours: {
      sun: [['00:00', '00:01']],
      mon: [['00:00', '00:01']],
      tue: [['00:00', '00:01']],
      wed: [['00:00', '00:01']],
      thu: [['00:00', '00:01']],
      fri: [['00:00', '00:01']],
      sat: [['00:00', '00:01']],
    },
  }),
  place({ slug: 'unknown-hours', name: 'Rescue Group', type: 'RESCUE', is24x7: false, hours: {} }),
  place({ slug: 'ambulance', name: 'Night Ambulance', type: 'AMBULANCE', is24x7: true }),
]

const json = (body: unknown) => () => Response.json(body)

/** Every public content address with the data above. */
export const CONTENT = {
  'GET /api/v1/first-aid': json(GUIDES.map(summary)),
  ...Object.fromEntries(GUIDES.map((one) => [`GET /api/v1/first-aid/${one.slug}`, json(one)])),
  'GET /api/v1/foods': json(FOODS),
  'GET /api/v1/breeds': json(BREEDS.map(breedSummary)),
  ...Object.fromEntries(BREEDS.map((one) => [`GET /api/v1/breeds/${one.slug}`, json(one)])),
  'GET /api/v1/directory': json(PLACES),
  ...Object.fromEntries(
    PLACES.map((one) => [
      `GET /api/v1/directory/${one.slug}`,
      json({
        entry: one,
        city: 'Bengaluru',
        ward: null,
        email: null,
        services: [],
        verifiedBy: null,
        verifyMethod: null,
      }),
    ]),
  ),
  'GET /api/v1/ngos': json([]),
}

/** A Health Card dog as GET /api/v1/me/dogs sends it. */
export const dogReply = (overrides: Record<string, unknown> = {}) => ({
  id: 7,
  name: 'Bruno',
  breed: 'Indie',
  breedSlug: 'indie',
  sex: 'MALE',
  birthDate: '2022-01-01',
  birthDateIsApprox: false,
  sterilised: true,
  microchip: null,
  colour: '',
  city: null,
  photoMediaId: null,
  health: {
    vaccinations: [],
    parasites: [],
    allergies: [],
    conditions: [],
    medicines: [],
    weights: [],
    vet: null,
    emergencyContact: null,
  },
  nextDue: null,
  updatedAt: '2026-12-24T10:00:00Z',
  ...overrides,
})

/** A date `days` from today, as yyyy-mm-dd. */
export const daysFromToday = (days: number) =>
  new Date(Date.now() + days * 24 * 60 * 60 * 1000).toISOString().slice(0, 10)
