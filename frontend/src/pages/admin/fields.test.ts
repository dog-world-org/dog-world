import { describe, expect, test } from 'vitest'
import { fromText, read, toText, write } from './fields'
import { slugFrom } from './specs'

describe('admin form fields', () => {
  test('writing a nested value keeps everything else in the form', () => {
    const form = {
      name: 'Cessna',
      details: { source_url: 'https://a.example', consent_date: '2026-12-01' },
    }
    const changed = write(form, 'details.note', 'Night duty vet')

    expect(changed).toEqual({
      name: 'Cessna',
      details: {
        source_url: 'https://a.example',
        consent_date: '2026-12-01',
        note: 'Night duty vet',
      },
    })
    expect(form.details).not.toHaveProperty('note')
    expect(read(changed, 'details.consent_date')).toBe('2026-12-01')
  })

  test('opening hours round-trip between the box and the stored shape', () => {
    const hours = {
      mon: [
        ['09:00', '13:00'],
        ['16:00', '20:00'],
      ],
      sat: [['10:00', '14:00']],
    }
    const text = toText('hours', hours)

    expect(text).toBe('mon 09:00-13:00, 16:00-20:00\nsat 10:00-14:00')
    expect(fromText('hours', text)).toEqual(hours)
  })

  test('sources keep title, link and date, and a bare link is accepted', () => {
    expect(
      fromText(
        'sources',
        'PDSA heatstroke | https://pdsa.example/heat | 2026-12-20\nhttps://vca.example',
      ),
    ).toEqual([
      { title: 'PDSA heatstroke', url: 'https://pdsa.example/heat', date: '2026-12-20' },
      { title: 'https://vca.example', url: 'https://vca.example', date: '' },
    ])
  })

  test('breed health lines become items, with the kind in capitals', () => {
    expect(fromText('health', 'disease | Hip dysplasia | Keep lean')).toEqual([
      { kind: 'DISEASE', name: 'Hip dysplasia', note: 'Keep lean' },
    ])
  })

  test('empty boxes are sent as nothing, lists as empty lists, numbers as numbers', () => {
    expect(fromText('text', '  ')).toBeNull()
    expect(fromText('lines', '\n \n')).toEqual([])
    expect(fromText('number', '12.97')).toBe(12.97)
    expect(fromText('number', '')).toBeNull()
  })

  test('a web address name is made from the name', () => {
    expect(slugFrom('Cessna Lifeline, Domlur')).toBe('cessna-lifeline-domlur')
  })
})
