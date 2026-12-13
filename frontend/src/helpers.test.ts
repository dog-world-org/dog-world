import { expect, test } from 'vitest'
import { linkToken } from './linkToken'
import { describeDevice } from './pages/account/describeDevice'
import { passwordStrength } from './passwordStrength'

test('reads the token from an email link', () => {
  expect(linkToken('#token=abc-123')).toBe('abc-123')
  expect(linkToken('')).toBe('')
})

test('gives a password hint', () => {
  expect(passwordStrength('abcdefghi')).toBe('tooShort')
  expect(passwordStrength('abcdefghij')).toBe('fair')
  expect(passwordStrength('purple-kettle-runs-far')).toBe('strong')
})

test('names a device', () => {
  expect(describeDevice('Mozilla/5.0 (Linux; Android 15) Chrome/140.0 Mobile Safari/537.36')).toBe(
    'Chrome, Android',
  )
  // Edge also calls itself Chrome and Safari.
  expect(describeDevice('Mozilla/5.0 (Windows NT 10.0) Chrome/140.0 Safari/537.36 Edg/140.0')).toBe(
    'Edge, Windows',
  )
  expect(describeDevice(null)).toBe('')
})
