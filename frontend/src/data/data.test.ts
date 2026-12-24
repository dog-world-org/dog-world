import { describe, expect, test } from 'vitest'
import { allowedActions, changedFields, type AdminUser, type Revision } from './admin'
import { filterBreeds } from './breeds'
import { distanceKm, openNow } from './directory'
import { age, dueSoon, type Dog } from './dogs'
import { findGuides } from './firstAid'
import { findFoods } from './foods'
import { BREEDS, breedSummary, FOODS, GUIDES } from '../test-data'
import { groupResults } from './search'
import { rangeText } from './breeds'

// 10:00 on a Monday in Bengaluru is 04:30 UTC.
const MONDAY_10AM_IST = new Date('2026-12-14T04:30:00Z')
const MONDAY_11PM_IST = new Date('2026-12-14T17:30:00Z')

describe('open now', () => {
  const hours = { mon: [['09:00', '17:00']] as [string, string][] }

  test('is open inside the hours, in India time whatever the device clock zone', () => {
    expect(openNow({ hours, is24x7: false }, MONDAY_10AM_IST)).toBe(true)
  })

  test('is closed outside the hours', () => {
    expect(openNow({ hours, is24x7: false }, MONDAY_11PM_IST)).toBe(false)
  })

  test('is closed on a day with no hours listed', () => {
    expect(openNow({ hours, is24x7: false }, new Date('2026-12-15T04:30:00Z'))).toBe(false)
  })

  test('is unknown, never "open", when no hours are known', () => {
    expect(openNow({ hours: {}, is24x7: false }, MONDAY_10AM_IST)).toBeNull()
  })

  test('a 24x7 place is always open', () => {
    expect(openNow({ hours: {}, is24x7: true }, MONDAY_11PM_IST)).toBe(true)
  })
})

test('distance from Domlur to Koramangala is about 3.5 km', () => {
  const km = distanceKm({ lat: 12.9611, lng: 77.6388 }, { lat: 12.9333, lng: 77.628 })
  expect(km).toBeGreaterThan(3)
  expect(km).toBeLessThan(4)
})

describe('due soon', () => {
  const today = new Date('2026-12-15T06:00:00Z')
  const dog = (overrides: Partial<Dog>): Dog => ({
    id: 1,
    name: 'Bruno',
    photoMediaId: null,
    breed: 'Indie',
    sex: 'MALE',
    birthDate: '2022-01-01',
    birthDateIsApprox: false,
    sterilised: true,
    microchip: null,
    colour: '',
    photoTone: '',
    vaccinations: [],
    parasites: [],
    allergies: [],
    conditions: [],
    medicines: [],
    weights: [],
    vet: null,
    emergencyContact: null,
    ...overrides,
  })

  test('lists overdue first, then soonest, and leaves out what is far away', () => {
    const items = dueSoon(
      [
        dog({
          vaccinations: [
            { name: 'Rabies', givenOn: '2025-12-22', nextDue: '2026-12-22', vet: null },
            { name: 'DHPPi', givenOn: '2026-06-01', nextDue: '2027-06-01', vet: null },
          ],
          parasites: [
            {
              type: 'DEWORMING',
              product: 'Dewormer',
              givenOn: '2026-09-10',
              nextDue: '2026-12-10',
            },
          ],
        }),
      ],
      today,
    )
    expect(items.map((item) => [item.what, item.inDays])).toEqual([
      ['Dewormer', -5],
      ['Rabies', 7],
    ])
    expect(items[0].kind).toBe('deworming')
  })

  test('something with no next date is never due', () => {
    expect(
      dueSoon(
        [
          dog({
            vaccinations: [{ name: 'Rabies', givenOn: '2026-01-01', nextDue: null, vet: null }],
          }),
        ],
        today,
      ),
    ).toEqual([])
  })

  test('age counts whole months', () => {
    expect(age('2022-12-20', today)).toEqual({ years: 3, months: 11 })
    expect(age('2022-12-15', today)).toEqual({ years: 4, months: 0 })
  })

  test('age is unknown when the birth date is not known', () => {
    expect(age(null, today)).toBeNull()
  })
})

describe('food search', () => {
  test('finds a food by an Indian name', () => {
    expect(findFoods(FOODS, 'eerulli').map((food) => food.slug)).toEqual(['onion'])
  })

  test('matches the start of a word, so "ice" does not find "rice"', () => {
    expect(findFoods(FOODS, 'ice')).toEqual([])
    expect(findFoods(FOODS, 'ric').map((food) => food.slug)).toContain('rice')
  })
})

test('first aid search needs every word to match', () => {
  expect(findGuides(GUIDES, 'ate chocolate').map((guide) => guide.slug)).toEqual(['poisoning'])
  expect(findGuides(GUIDES, 'chocolate bone')).toEqual([])
})

test('breed filters combine and keep the server order', () => {
  const list = BREEDS.map(breedSummary)
  expect(filterBreeds(list, { heat: true, apartment: true }).map((breed) => breed.slug)).toEqual([
    'indie',
  ])
  expect(filterBreeds(list, { size: 'large' }).map((breed) => breed.slug)).toEqual([
    'labrador',
    'husky',
  ])
  expect(filterBreeds(list, {}).map((breed) => breed.slug)).toEqual(list.map((breed) => breed.slug))
})

describe('breed ranges', () => {
  test('shows one number when both ends are the same, and nothing when unknown', () => {
    expect(rangeText({ min: 15, max: 30 })).toBe('15–30')
    expect(rangeText({ min: 12, max: 12 })).toBe('12')
    expect(rangeText(null)).toBeNull()
  })
})

test('search results are grouped as the page shows them, first aid apart from guides', () => {
  const groups = groupResults([
    {
      type: 'FIRST_AID',
      slug: 'poisoning',
      title: 'Poisoning',
      snippet: null,
      url: '/first-aid/poisoning',
    },
    {
      type: 'LAW_GUIDE',
      slug: 'feeding',
      title: 'Feeding',
      snippet: null,
      url: '/street-dogs#feeding',
    },
    { type: 'HOSPITAL', slug: 'cessna', title: 'Cessna', snippet: null, url: '/directory/cessna' },
    { type: 'FOOD', slug: 'grapes', title: 'Grapes', snippet: null, url: '/is-it-safe?q=Grapes' },
  ])
  expect(groups.firstAid.map((one) => one.slug)).toEqual(['poisoning'])
  expect(groups.guides.map((one) => one.slug)).toEqual(['feeding'])
  expect(groups.places.map((one) => one.slug)).toEqual(['cessna'])
  expect(groups.foods.map((one) => one.slug)).toEqual(['grapes'])
  expect(groups.breeds).toEqual([])
})

describe('who may manage whom (the screen hides what the server refuses)', () => {
  const person = (role: AdminUser['role']): AdminUser => ({
    id: 9,
    displayName: 'X',
    email: 'x@example.org',
    role,
    status: 'ACTIVE',
    emailVerified: true,
  })

  test('an ADMIN can manage a USER but not change roles', () => {
    expect(allowedActions('ADMIN', person('USER'))).toEqual({
      disable: true,
      remove: true,
      changeRole: false,
    })
  })

  test.each(['ADMIN', 'OWNER'] as const)('an ADMIN cannot touch an %s', (role) => {
    expect(allowedActions('ADMIN', person(role))).toEqual({
      disable: false,
      remove: false,
      changeRole: false,
    })
  })

  test('an OWNER manages an ADMIN but never another OWNER', () => {
    expect(allowedActions('OWNER', person('ADMIN'))).toEqual({
      disable: true,
      remove: true,
      changeRole: true,
    })
    expect(allowedActions('OWNER', person('OWNER'))).toEqual({
      disable: false,
      remove: false,
      changeRole: false,
    })
  })
})

describe('history of a listing', () => {
  const revision = (version: number, status: string, form: Record<string, unknown>): Revision => ({
    version,
    editorId: 1,
    savedAt: '2026-12-24T10:00:00Z',
    snapshot: { id: 4, status, form },
  })

  test('names the fields that changed since the version before, status included', () => {
    const older = revision(1, 'DRAFT', { name: 'Cessna', phones: ['1'], area: 'Domlur' })
    const newer = revision(2, 'PUBLISHED', { name: 'Cessna', phones: ['1', '2'], area: 'Domlur' })

    expect(changedFields(newer, older)).toEqual(['status', 'phones'])
  })

  test('the first version lists no changes', () => {
    expect(changedFields(revision(1, 'DRAFT', { name: 'Cessna' }), undefined)).toEqual([])
  })
})
