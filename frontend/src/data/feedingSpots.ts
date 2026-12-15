/**
 * Feeding spots approved by the city (GBA in Bengaluru). We do not have the official list yet,
 * so these three are made up to show the layout and are named "Sample". Only spots from an
 * official list may ever be published (Plan.md, decision 2026-12-13).
 */
export type FeedingSpot = {
  slug: string
  name: string
  ward: string
  landmark: string
  times: string
  approvedBy: string
  sourceUrl: string | null
  sourceDate: string
  latitude: number
  longitude: number
}

export const SPOTS: FeedingSpot[] = [
  {
    slug: 'sample-1',
    name: 'Sample spot 1',
    ward: 'Sample ward, east',
    landmark: 'Beside a park gate (sample)',
    times: '6–8 am, 7–9 pm',
    approvedBy: 'GBA (sample)',
    sourceUrl: null,
    sourceDate: '2026-02-14',
    latitude: 12.97,
    longitude: 77.64,
  },
  {
    slug: 'sample-2',
    name: 'Sample spot 2',
    ward: 'Sample ward, south',
    landmark: 'Near a bus stop (sample)',
    times: '6–8 am',
    approvedBy: 'GBA (sample)',
    sourceUrl: null,
    sourceDate: '2026-02-14',
    latitude: 12.92,
    longitude: 77.6,
  },
  {
    slug: 'sample-3',
    name: 'Sample spot 3',
    ward: 'Sample ward, north',
    landmark: 'Corner of a playground (sample)',
    times: '7–9 pm',
    approvedBy: 'GBA (sample)',
    sourceUrl: null,
    sourceDate: '2026-02-14',
    latitude: 13.03,
    longitude: 77.59,
  },
]

export async function loadSpots(): Promise<FeedingSpot[]> {
  return SPOTS
}
