import { describe, expect, test } from 'vitest'
import { allowedActions, type AdminUser } from './admin'
import { BREEDS, filterBreeds } from './breeds'
import { distanceKm, openNow } from './directory'
import { age, dueSoon, type Dog } from './dogs'
import { findGuides, GUIDES } from './firstAid'
import { findFoods, FOODS } from './foods'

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
})

describe('food search', () => {
  test('finds a food by an Indian name', () => {
    expect(findFoods(FOODS, 'eerulli').map((food) => food.slug)).toEqual(['onion'])
  })

  test('matches the start of a word, so "ice" does not find "rice"', () => {
    expect(findFoods(FOODS, 'ice')).toEqual([])
    expect(findFoods(FOODS, 'ric').map((food) => food.slug)).toContain('rice')
  })

  test('every toxic food links to the poisoning guide', () => {
    for (const food of FOODS.filter((one) => one.verdict === 'TOXIC'))
      expect(food.guide).toBe('poisoning')
  })
})

test('first aid search needs every word to match', () => {
  expect(findGuides(GUIDES, 'ate chocolate').map((guide) => guide.slug)).toEqual(['poisoning'])
  expect(findGuides(GUIDES, 'chocolate bone')).toEqual([])
})

test('breed filters combine, and Indian breeds come first', () => {
  const coolFlat = filterBreeds(BREEDS, { heat: true, apartment: true })
  expect(coolFlat.map((breed) => breed.slug)).toEqual(['indie'])
  const all = filterBreeds(BREEDS, {})
  const firstForeign = all.findIndex((breed) => !breed.indian)
  expect(all.slice(firstForeign).every((breed) => !breed.indian)).toBe(true)
})

describe('who may manage whom (the screen hides what the server refuses)', () => {
  const person = (role: AdminUser['role']): AdminUser => ({
    id: 9,
    displayName: 'X',
    email: 'x@example.org',
    role,
    status: 'ACTIVE',
    joined: '',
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

test('the Indie leads the breed list', () => {
  expect(filterBreeds(BREEDS, {})[0].slug).toBe('indie')
})
