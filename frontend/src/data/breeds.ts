/**
 * Breeds, Indian breeds first. UI-first sample text, to be checked by a vet and replaced by
 * GET /api/v1/breeds. Weights and lifespans are typical ranges, not targets.
 */
export type Level = 'low' | 'medium' | 'high'
export type Size = 'small' | 'medium' | 'large'

export type Breed = {
  slug: string
  name: string
  indian: boolean
  size: Size
  energy: Level
  coat: 'short' | 'medium' | 'long'
  /** How well the breed copes with Indian heat. */
  heat: Level
  apartment: boolean
  weightKg: [number, number]
  lifespanYears: [number, number]
  tagline: string
  overview: string
  health: { kind: 'disease' | 'allergy' | 'food'; name: string; note: string }[]
  food: string
  care: string
  india: string
  /** A plain colour for the card's picture area until real photos are uploaded. */
  tone: string
}

export const BREEDS: Breed[] = [
  {
    slug: 'indie',
    name: 'Indian Pariah Dog (Indie)',
    indian: true,
    size: 'medium',
    energy: 'medium',
    coat: 'short',
    heat: 'high',
    apartment: true,
    weightKg: [15, 30],
    lifespanYears: [13, 16],
    tone: '#d6a574',
    tagline: 'Bred by India itself. Hardy, clever and loyal.',
    overview:
      'One of the oldest dog types in the world, shaped by thousands of years of living alongside people in India. Alert, independent and very loyal to their family. Most street dogs you meet are Indies, and they make wonderful companions.',
    health: [
      {
        kind: 'disease',
        name: 'Tick fever',
        note: 'Common outdoors. Use tick prevention all year.',
      },
      {
        kind: 'disease',
        name: 'Skin infections',
        note: 'Usually from ticks, fleas or wet weather.',
      },
    ],
    food: 'Does well on a balanced dog diet. Watch portions once sterilised: Indies gain weight easily on home food.',
    care: 'Short coat, little grooming. Needs two good walks a day and something to think about.',
    india:
      'Made for this climate. The best choice for most Indian homes, and thousands wait for adoption.',
  },
  {
    slug: 'rajapalayam',
    name: 'Rajapalayam',
    indian: true,
    size: 'large',
    energy: 'high',
    coat: 'short',
    heat: 'high',
    apartment: false,
    weightKg: [22, 30],
    lifespanYears: [10, 12],
    tone: '#e8e2d6',
    tagline: 'A tall, white sighthound from Tamil Nadu.',
    overview:
      'A royal hunting breed from Rajapalayam in Tamil Nadu. Graceful, protective and attached to one family. Needs an experienced owner.',
    health: [
      {
        kind: 'disease',
        name: 'Deafness',
        note: 'Some white dogs are born deaf. Ask for a hearing check.',
      },
      { kind: 'disease', name: 'Skin problems', note: 'The thin coat burns and gets infections.' },
    ],
    food: 'Lean, active dog: high-quality protein, no fattening home food.',
    care: 'Daily long runs in a fenced space. Wary of strangers, so early socialising matters.',
    india: 'Handles heat well. Needs space more than air conditioning.',
  },
  {
    slug: 'mudhol-hound',
    name: 'Mudhol Hound',
    indian: true,
    size: 'large',
    energy: 'high',
    coat: 'short',
    heat: 'high',
    apartment: false,
    weightKg: [20, 28],
    lifespanYears: [12, 14],
    tone: '#c9a27c',
    tagline: 'Karnataka’s own sighthound, fast and gentle.',
    overview:
      'From Mudhol in north Karnataka, also called the Caravan Hound. Lean, fast and calm at home once it has run.',
    health: [{ kind: 'disease', name: 'Injuries from running', note: 'Thin skin cuts easily.' }],
    food: 'Lean dog that burns a lot: high-quality protein in two meals.',
    care: 'Needs to run free in a safe, fenced area. Feels the cold.',
    india: 'Very well suited to the Deccan climate.',
  },
  {
    slug: 'chippiparai',
    name: 'Chippiparai',
    indian: true,
    size: 'large',
    energy: 'high',
    coat: 'short',
    heat: 'high',
    apartment: false,
    weightKg: [15, 22],
    lifespanYears: [12, 14],
    tone: '#b88a5c',
    tagline: 'A slim, loyal sighthound from south Tamil Nadu.',
    overview: 'A lean hunting hound, reserved with strangers and very loyal to its family.',
    health: [{ kind: 'disease', name: 'Skin problems', note: 'Thin coat, watch for sores.' }],
    food: 'Protein-rich, lean diet.',
    care: 'Daily running. Gentle training.',
    india: 'Built for the southern heat.',
  },
  {
    slug: 'kombai',
    name: 'Kombai',
    indian: true,
    size: 'large',
    energy: 'high',
    coat: 'short',
    heat: 'high',
    apartment: false,
    weightKg: [25, 35],
    lifespanYears: [12, 14],
    tone: '#a36b3f',
    tagline: 'A strong, brave guardian from Tamil Nadu.',
    overview: 'A sturdy, muscular guard dog, devoted to its family. Needs firm, kind training.',
    health: [
      { kind: 'disease', name: 'Hip problems', note: 'Less common than in foreign large breeds.' },
    ],
    food: 'Protein-rich diet for a muscular dog.',
    care: 'Lots of exercise and early socialising.',
    india: 'Copes well with heat.',
  },
  {
    slug: 'rampur-hound',
    name: 'Rampur Greyhound',
    indian: true,
    size: 'large',
    energy: 'high',
    coat: 'short',
    heat: 'medium',
    apartment: false,
    weightKg: [27, 32],
    lifespanYears: [10, 12],
    tone: '#9aa3a8',
    tagline: 'A powerful hound from north India.',
    overview: 'Bred in Rampur, Uttar Pradesh. Strong, fast and gentle with family.',
    health: [
      { kind: 'disease', name: 'Bloat', note: 'Deep chest: avoid exercise right after meals.' },
    ],
    food: 'Two or three smaller meals rather than one big one.',
    care: 'Needs space to run.',
    india: 'Prefers cooler mornings and evenings for exercise.',
  },
  {
    slug: 'labrador',
    name: 'Labrador Retriever',
    indian: false,
    size: 'large',
    energy: 'high',
    coat: 'short',
    heat: 'low',
    apartment: false,
    weightKg: [25, 36],
    lifespanYears: [10, 12],
    tone: '#e3c27a',
    tagline: 'Friendly, food-loving and eager to please.',
    overview:
      'Gentle with children and easy to train. One of the most common breeds in Indian cities.',
    health: [
      {
        kind: 'disease',
        name: 'Hip and elbow dysplasia',
        note: 'Keep them lean; avoid stairs and jumps when young.',
      },
      { kind: 'disease', name: 'Obesity', note: 'Labradors will eat anything. Measure meals.' },
      { kind: 'disease', name: 'Ear infections', note: 'Dry the ears after baths and swims.' },
    ],
    food: 'Measured portions. Treats count as food.',
    care: 'Weekly brushing; heavy shedding twice a year. Daily exercise.',
    india: 'Struggles in heat. Walk only early morning and late evening in summer.',
  },
  {
    slug: 'golden-retriever',
    name: 'Golden Retriever',
    indian: false,
    size: 'large',
    energy: 'high',
    coat: 'long',
    heat: 'low',
    apartment: false,
    weightKg: [25, 34],
    lifespanYears: [10, 12],
    tone: '#d9a55b',
    tagline: 'Gentle and loving, with a coat that needs care.',
    overview: 'Patient, affectionate family dogs. Their thick coat makes Indian summers hard.',
    health: [
      { kind: 'disease', name: 'Hip dysplasia', note: 'Keep them lean.' },
      { kind: 'allergy', name: 'Skin allergies', note: 'Hot spots in the humid months.' },
    ],
    food: 'Measured portions; a vet may suggest fish oil for the skin.',
    care: 'Brush several times a week. Do not shave the coat: it protects from sun.',
    india: 'Needs a cool room in summer.',
  },
  {
    slug: 'german-shepherd',
    name: 'German Shepherd',
    indian: false,
    size: 'large',
    energy: 'high',
    coat: 'medium',
    heat: 'medium',
    apartment: false,
    weightKg: [22, 40],
    lifespanYears: [9, 13],
    tone: '#8a6a45',
    tagline: 'Smart, loyal and needs a job to do.',
    overview: 'Very trainable and protective. Bored shepherds become anxious.',
    health: [
      {
        kind: 'disease',
        name: 'Hip dysplasia',
        note: 'Ask about the parents’ hips when adopting.',
      },
      { kind: 'disease', name: 'Weak back legs (degenerative myelopathy)', note: 'In older dogs.' },
    ],
    food: 'Large-breed food; split into two meals.',
    care: 'Daily training and exercise. Brush twice a week.',
    india: 'Manages with shade and cool walks.',
  },
  {
    slug: 'beagle',
    name: 'Beagle',
    indian: false,
    size: 'medium',
    energy: 'high',
    coat: 'short',
    heat: 'medium',
    apartment: true,
    weightKg: [9, 14],
    lifespanYears: [12, 15],
    tone: '#c98d52',
    tagline: 'A merry nose on legs.',
    overview: 'Curious, friendly and vocal. Follows its nose everywhere, so keep it on a lead.',
    health: [
      { kind: 'disease', name: 'Obesity', note: 'Beagles beg well. Measure meals.' },
      { kind: 'disease', name: 'Ear infections', note: 'Check the long ears weekly.' },
    ],
    food: 'Measured portions; beware of food left in reach.',
    care: 'Long sniffy walks. Does not like being alone for long.',
    india: 'Copes with care in heat.',
  },
  {
    slug: 'shih-tzu',
    name: 'Shih Tzu',
    indian: false,
    size: 'small',
    energy: 'low',
    coat: 'long',
    heat: 'low',
    apartment: true,
    weightKg: [4, 7],
    lifespanYears: [10, 16],
    tone: '#e6d3b8',
    tagline: 'A small, affectionate lap dog.',
    overview: 'Friendly and happy indoors. Its flat face makes heat and hard exercise risky.',
    health: [
      { kind: 'disease', name: 'Breathing problems', note: 'Flat face: avoid heat and hard play.' },
      { kind: 'disease', name: 'Eye injuries', note: 'Prominent eyes scratch easily.' },
    ],
    food: 'Small kibble; watch the teeth.',
    care: 'Daily brushing or a short trim every few weeks. Clean the eyes daily.',
    india: 'Needs to stay cool indoors in summer.',
  },
  {
    slug: 'siberian-husky',
    name: 'Siberian Husky',
    indian: false,
    size: 'large',
    energy: 'high',
    coat: 'long',
    heat: 'low',
    apartment: false,
    weightKg: [16, 27],
    lifespanYears: [12, 14],
    tone: '#b7c0c7',
    tagline: 'Bred for snow. Think twice in India.',
    overview:
      'A sled dog from Siberia with a thick double coat. Beautiful, but Indian heat is hard on them and many are given up.',
    health: [
      { kind: 'disease', name: 'Heatstroke', note: 'High risk in Indian summers.' },
      { kind: 'disease', name: 'Eye problems', note: 'Cataracts and other eye diseases.' },
    ],
    food: 'Measured, high-quality diet.',
    care: 'Hours of exercise every day; needs air conditioning in summer.',
    india:
      'Poorly suited to most of India. If you love the look, consider adopting a husky given up by someone else.',
  },
]

export async function loadBreeds(): Promise<Breed[]> {
  return BREEDS
}

export async function loadBreed(slug: string): Promise<Breed | undefined> {
  return BREEDS.find((breed) => breed.slug === slug)
}

export type BreedFilters = { size?: Size; heat?: boolean; apartment?: boolean; indian?: boolean }

/** The Indie first, then other Indian breeds, then A to Z. */
export function filterBreeds(breeds: Breed[], filters: BreedFilters): Breed[] {
  return breeds
    .filter((breed) => !filters.size || breed.size === filters.size)
    .filter((breed) => !filters.heat || breed.heat === 'high')
    .filter((breed) => !filters.apartment || breed.apartment)
    .filter((breed) => !filters.indian || breed.indian)
    .sort(
      (a, b) =>
        Number(b.slug === 'indie') - Number(a.slug === 'indie') ||
        Number(b.indian) - Number(a.indian) ||
        a.name.localeCompare(b.name),
    )
}
