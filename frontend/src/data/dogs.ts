/**
 * Health Card: a signed-in person's own dogs. The shape follows the `dog` table's `health` JSONB in
 * Phase1.md. UI-first: two sample dogs held in memory until /api/v1/me/dogs exists (PENDING 11).
 * Dates are made relative to today so the "due soon" list always has something to show.
 */
export type Vaccination = {
  name: string
  givenOn: string
  nextDue: string | null
  vet: string | null
}
export type Parasite = {
  type: 'DEWORMING' | 'TICK_FLEA'
  product: string
  givenOn: string
  nextDue: string | null
}
export type Medicine = { name: string; dose: string; from: string; to: string | null }

export type Dog = {
  id: number
  name: string
  breed: string
  sex: 'MALE' | 'FEMALE'
  birthDate: string
  birthDateIsApprox: boolean
  sterilised: boolean
  microchip: string | null
  colour: string
  photoTone: string
  vaccinations: Vaccination[]
  parasites: Parasite[]
  allergies: string[]
  conditions: string[]
  medicines: Medicine[]
  weights: { date: string; kg: number }[]
  vet: { name: string; clinic: string; phone: string } | null
  emergencyContact: { name: string; phone: string } | null
}

const DAY = 24 * 60 * 60 * 1000
/** A date `days` from today as YYYY-MM-DD. */
const from = (days: number) => new Date(Date.now() + days * DAY).toISOString().slice(0, 10)

let dogs: Dog[] = [
  {
    id: 1,
    name: 'Bruno',
    breed: 'Indie',
    sex: 'MALE',
    birthDate: from(-4 * 365),
    birthDateIsApprox: true,
    sterilised: true,
    microchip: '985 112 004 567 321',
    colour: 'Fawn with a white chest',
    photoTone: '#d6a574',
    vaccinations: [
      {
        name: 'Anti-rabies',
        givenOn: from(-358),
        nextDue: from(7),
        vet: 'Dr. Sample, sample clinic',
      },
      {
        name: 'DHPPi + Lepto (9-in-1)',
        givenOn: from(-300),
        nextDue: from(65),
        vet: 'Dr. Sample, sample clinic',
      },
    ],
    parasites: [
      { type: 'DEWORMING', product: 'Sample dewormer', givenOn: from(-88), nextDue: from(-2) },
      { type: 'TICK_FLEA', product: 'Sample spot-on', givenOn: from(-20), nextDue: from(10) },
    ],
    allergies: ['Chicken'],
    conditions: [],
    medicines: [],
    weights: [
      { date: from(-300), kg: 19.2 },
      { date: from(-200), kg: 20.1 },
      { date: from(-100), kg: 21.4 },
      { date: from(-10), kg: 21.0 },
    ],
    vet: { name: 'Dr. Sample', clinic: 'Sample clinic, Indiranagar', phone: '+91 00000 00000' },
    emergencyContact: { name: 'Sample contact', phone: '+91 00000 00001' },
  },
  {
    id: 2,
    name: 'Mishti',
    breed: 'Beagle',
    sex: 'FEMALE',
    birthDate: from(-2 * 365 - 40),
    birthDateIsApprox: false,
    sterilised: false,
    microchip: null,
    colour: 'Tricolour',
    photoTone: '#c98d52',
    vaccinations: [
      { name: 'Anti-rabies', givenOn: from(-150), nextDue: from(215), vet: null },
      { name: 'DHPPi + Lepto (9-in-1)', givenOn: from(-150), nextDue: from(215), vet: null },
    ],
    parasites: [
      { type: 'DEWORMING', product: 'Sample dewormer', givenOn: from(-40), nextDue: from(50) },
    ],
    allergies: [],
    conditions: ['Ear infections (seasonal)'],
    medicines: [
      { name: 'Sample ear drops', dose: '2 drops, twice a day', from: from(-3), to: from(4) },
    ],
    weights: [
      { date: from(-150), kg: 10.5 },
      { date: from(-30), kg: 11.2 },
    ],
    vet: null,
    emergencyContact: null,
  },
]

export async function loadDogs(): Promise<Dog[]> {
  return dogs
}

export async function loadDog(id: number): Promise<Dog | undefined> {
  return dogs.find((dog) => dog.id === id)
}

/** Adds a dog with only the basics; the rest is filled in on its page. */
export async function addDog(
  basics: Pick<Dog, 'name' | 'breed' | 'sex' | 'birthDate' | 'sterilised'>,
): Promise<Dog> {
  const dog: Dog = {
    ...basics,
    id: Math.max(0, ...dogs.map((each) => each.id)) + 1,
    birthDateIsApprox: false,
    microchip: null,
    colour: '',
    photoTone: '#9fc9c3',
    vaccinations: [],
    parasites: [],
    allergies: [],
    conditions: [],
    medicines: [],
    weights: [],
    vet: null,
    emergencyContact: null,
  }
  dogs = [...dogs, dog]
  return dog
}

export type Due = {
  dogId: number
  dogName: string
  what: string
  kind: 'vaccine' | 'deworming' | 'tickFlea'
  date: string
  /** Days from today: negative means overdue. */
  inDays: number
}

/** Everything due within `withinDays` (and anything overdue), soonest first. */
export function dueSoon(list: Dog[], today: Date, withinDays = 30): Due[] {
  const start = Date.UTC(today.getUTCFullYear(), today.getUTCMonth(), today.getUTCDate())
  const days = (date: string) => Math.round((Date.parse(date) - start) / DAY)
  const items: Due[] = []
  for (const dog of list) {
    for (const vaccine of dog.vaccinations) {
      if (vaccine.nextDue)
        items.push({
          dogId: dog.id,
          dogName: dog.name,
          what: vaccine.name,
          kind: 'vaccine',
          date: vaccine.nextDue,
          inDays: days(vaccine.nextDue),
        })
    }
    for (const treatment of dog.parasites) {
      if (treatment.nextDue)
        items.push({
          dogId: dog.id,
          dogName: dog.name,
          what: treatment.product,
          kind: treatment.type === 'DEWORMING' ? 'deworming' : 'tickFlea',
          date: treatment.nextDue,
          inDays: days(treatment.nextDue),
        })
    }
  }
  return items.filter((item) => item.inDays <= withinDays).sort((a, b) => a.inDays - b.inDays)
}

/** Age in whole years and months, for "4 years 2 months". */
export function age(birthDate: string, today: Date): { years: number; months: number } {
  const birth = new Date(birthDate)
  let months =
    (today.getFullYear() - birth.getFullYear()) * 12 + today.getMonth() - birth.getMonth()
  if (today.getDate() < birth.getDate()) months -= 1
  return { years: Math.floor(months / 12), months: months % 12 }
}
