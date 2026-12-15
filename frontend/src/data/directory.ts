import places from './sample/places.json'

/**
 * Vets, rescue groups, ambulances and helplines for the directory.
 * UI-first: the list is the Bengaluru data already in V1__initial.sql, read from a file, until
 * GET /api/v1/directory exists (Phase1.md PENDING 13). Coordinates are rough area centres.
 */
export type PlaceType = 'HOSPITAL' | 'CLINIC' | 'RESCUE' | 'AMBULANCE' | 'SHELTER' | 'HELPLINE'

export type Hours = Partial<Record<Day, [string, string][]>>

export type Place = {
  slug: string
  type: PlaceType
  name: string
  area: string | null
  address: string | null
  latitude: number | null
  longitude: number | null
  phones: string[]
  whatsapp: string | null
  website: string | null
  hours: Hours
  is24x7: boolean
  note: string | null
  verified: boolean
  verifiedAt: string | null
  sourceUrl: string | null
  sourceDate: string | null
}

export const PLACE_TYPES: PlaceType[] = ['HOSPITAL', 'RESCUE', 'AMBULANCE', 'HELPLINE']

export async function loadPlaces(): Promise<Place[]> {
  return places as Place[]
}

export async function loadPlace(slug: string): Promise<Place | undefined> {
  return (places as Place[]).find((place) => place.slug === slug)
}

type Day = 'sun' | 'mon' | 'tue' | 'wed' | 'thu' | 'fri' | 'sat'
const DAYS: Day[] = ['sun', 'mon', 'tue', 'wed', 'thu', 'fri', 'sat']

/** The day and "HH:MM" time in Bengaluru, whatever the device's time zone. */
function indiaNow(now: Date): { day: Day; time: string } {
  const parts = new Intl.DateTimeFormat('en-GB', {
    timeZone: 'Asia/Kolkata',
    weekday: 'short',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(now)
  const get = (type: string) => parts.find((part) => part.type === type)?.value ?? ''
  return {
    day: get('weekday').toLowerCase().slice(0, 3) as Day,
    time: `${get('hour')}:${get('minute')}`,
  }
}

/** True or false when the hours say so; null when nobody knows. Never guesses that a place is open. */
export function openNow(place: Pick<Place, 'hours' | 'is24x7'>, now: Date): boolean | null {
  if (place.is24x7) return true
  if (Object.keys(place.hours).length === 0) return null
  const { day, time } = indiaNow(now)
  return (place.hours[day] ?? []).some(([from, to]) => from <= time && time < to)
}

/** Today's hours as text, such as "09:00 to 23:00", or null if not known. */
export function hoursToday(place: Pick<Place, 'hours'>, now: Date): string | null {
  const today = place.hours[indiaNow(now).day]
  if (!today) return null
  return today.map(([from, to]) => `${from}–${to}`).join(', ')
}

export const DAY_ORDER = DAYS.slice(1).concat('sun')

/** Straight-line distance in kilometres. */
export function distanceKm(from: { lat: number; lng: number }, to: { lat: number; lng: number }) {
  const rad = (degrees: number) => (degrees * Math.PI) / 180
  const dLat = rad(to.lat - from.lat)
  const dLng = rad(to.lng - from.lng)
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(rad(from.lat)) * Math.cos(rad(to.lat)) * Math.sin(dLng / 2) ** 2
  return 6371 * 2 * Math.asin(Math.sqrt(a))
}

/** A Google Maps link: by coordinates when known, otherwise by name and address. */
export function directions(place: Place) {
  const where =
    place.latitude !== null && place.longitude !== null
      ? `${place.latitude},${place.longitude}`
      : [place.name, place.address, place.area].filter(Boolean).join(', ')
  return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(where)}`
}
