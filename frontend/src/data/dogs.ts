import { ApiError } from '../api'
import { authFetch, authRequest } from '../auth/session'
import { shrinkPhoto } from './photos'

/**
 * Health Card: a signed-in person's own dogs, from /api/v1/me/dogs. Only the owner can read or
 * change them; the server checks every call.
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
  sex: 'MALE' | 'FEMALE' | null
  birthDate: string | null
  birthDateIsApprox: boolean
  sterilised: boolean
  microchip: string | null
  colour: string
  /** The photo's id, or null. It changes with every new photo, so it also names the picture's version. */
  photoMediaId: number | null
  /** A soft colour for the picture area when there is no photo. */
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

type Health = Pick<
  Dog,
  | 'vaccinations'
  | 'parasites'
  | 'allergies'
  | 'conditions'
  | 'medicines'
  | 'weights'
  | 'vet'
  | 'emergencyContact'
>

type DogReply = Omit<Dog, keyof Health | 'photoTone'> & { health: Health }

const TONES = ['#d6a574', '#9fc9c3', '#c98d52', '#b9c7e6', '#e8c9a0', '#c7d9b7']

const DAY = 24 * 60 * 60 * 1000

function fromReply({ health, ...dog }: DogReply): Dog {
  return { ...dog, ...health, photoTone: TONES[dog.id % TONES.length] }
}

/** What the server stores: the basics plus the health record. */
function toForm(dog: Omit<Dog, 'id' | 'photoTone' | 'photoMediaId'>) {
  const {
    vaccinations,
    parasites,
    allergies,
    conditions,
    medicines,
    weights,
    vet,
    emergencyContact,
  } = dog
  return {
    name: dog.name,
    breed: dog.breed,
    sex: dog.sex,
    birthDate: dog.birthDate || null,
    birthDateIsApprox: dog.birthDateIsApprox,
    sterilised: dog.sterilised,
    microchip: dog.microchip || null,
    colour: dog.colour,
    health: {
      vaccinations,
      parasites,
      allergies,
      conditions,
      medicines,
      weights,
      vet,
      emergencyContact,
    },
  }
}

export async function loadDogs(): Promise<Dog[]> {
  return (await authFetch<DogReply[]>('/api/v1/me/dogs')).map(fromReply)
}

export async function loadDog(id: number): Promise<Dog | null> {
  try {
    return fromReply(await authFetch<DogReply>(`/api/v1/me/dogs/${id}`))
  } catch (error) {
    if ((error as { status?: number }).status === 404) return null
    throw error
  }
}

/** Adds a dog with only the basics; the rest is filled in on its page. */
export async function addDog(
  basics: Pick<Dog, 'name' | 'breed' | 'sex' | 'birthDate' | 'sterilised'>,
): Promise<Dog> {
  const dog = {
    ...basics,
    birthDateIsApprox: false,
    microchip: null,
    colour: '',
    vaccinations: [],
    parasites: [],
    allergies: [],
    conditions: [],
    medicines: [],
    weights: [],
    vet: null,
    emergencyContact: null,
  }
  return fromReply(await authFetch<DogReply>('/api/v1/me/dogs', 'POST', toForm(dog)))
}

/** Saves the whole card. */
export async function saveDog(dog: Dog): Promise<Dog> {
  return fromReply(await authFetch<DogReply>(`/api/v1/me/dogs/${dog.id}`, 'PUT', toForm(dog)))
}

export async function deleteDog(id: number): Promise<void> {
  await authFetch(`/api/v1/me/dogs/${id}`, 'DELETE')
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
export function age(
  birthDate: string | null,
  today: Date,
): { years: number; months: number } | null {
  if (!birthDate) return null
  const birth = new Date(birthDate)
  let months =
    (today.getFullYear() - birth.getFullYear()) * 12 + today.getMonth() - birth.getMonth()
  if (today.getDate() < birth.getDate()) months -= 1
  return { years: Math.floor(months / 12), months: months % 12 }
}

/** Sends a new photo for the dog, made smaller in the browser first. The server checks it again. */
export async function uploadPhoto(dogId: number, file: File): Promise<Dog> {
  const form = new FormData()
  form.append('photo', await shrinkPhoto(file), 'photo.jpg')
  const response = await authRequest(`/api/v1/me/dogs/${dogId}/photo`, {
    method: 'POST',
    body: form,
  })
  return fromReply(await readDog(response))
}

export async function removePhoto(dogId: number): Promise<Dog> {
  return fromReply(await authFetch<DogReply>(`/api/v1/me/dogs/${dogId}/photo`, 'DELETE'))
}

/** The dog's photo as a picture file. It needs the sign-in, so an <img> cannot load it by address. */
export async function loadPhoto(dogId: number): Promise<Blob> {
  const response = await authRequest(`/api/v1/me/dogs/${dogId}/photo`)
  if (!response.ok) throw new ApiError(response.status, 'photo.unknown')
  return response.blob()
}

async function readDog(response: Response): Promise<DogReply> {
  const body = await response.json().catch(() => undefined)
  if (!response.ok) throw new ApiError(response.status, body?.code ?? 'unknown')
  return body as DogReply
}
