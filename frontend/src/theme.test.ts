import { readFileSync } from 'node:fs'
import { describe, expect, test } from 'vitest'

// Vitest runs in the frontend folder.
const css = readFileSync('src/index.css', 'utf8')

/** The colour variables of one theme. */
function colours(block: string) {
  return Object.fromEntries(
    [...block.matchAll(/--([a-z-]+): (#[0-9a-f]{6});/g)].map((match) => [match[1], match[2]]),
  )
}

const darkStart = css.indexOf('@media (prefers-color-scheme: dark)')
const light = colours(css.slice(0, darkStart))
const dark = colours(css.slice(darkStart, css.indexOf('@theme')))

/** WCAG contrast ratio, from 1 (same colour) to 21 (black on white). */
function contrast(one: string, other: string) {
  const luminance = (hex: string) => {
    const [r, g, b] = [1, 3, 5].map((at) => {
      const value = parseInt(hex.slice(at, at + 2), 16) / 255
      return value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4
    })
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
  }
  const [high, low] = [luminance(one), luminance(other)].sort((a, b) => b - a)
  return (high + 0.05) / (low + 0.05)
}

const TEXT_PAIRS = [
  ['ink', 'page'],
  ['ink', 'surface'],
  ['muted', 'page'],
  ['muted', 'surface'],
  ['primary', 'page'],
  ['primary', 'surface'],
  ['on-primary', 'primary'],
  ['on-accent', 'accent'],
  ['on-danger', 'danger'],
  ['danger-ink', 'danger-soft'],
  ['warn-ink', 'warn-soft'],
  ['ok-ink', 'ok-soft'],
  ['primary-ink', 'primary-soft'],
  ['on-primary-deep', 'primary-deep'],
  ['accent-ink', 'accent-soft'],
  ['ink', 'primary-soft'],
]

describe.each([
  ['light', light],
  ['dark', dark],
])('%s theme', (_name, theme) => {
  test.each(TEXT_PAIRS)('%s text on %s can be read (4.5:1)', (text, background) => {
    expect(contrast(theme[text], theme[background])).toBeGreaterThanOrEqual(4.5)
  })

  test.each(['page', 'surface'])('box borders stand out from the %s (3:1)', (background) => {
    expect(contrast(theme.line, theme[background])).toBeGreaterThanOrEqual(3)
  })
})
