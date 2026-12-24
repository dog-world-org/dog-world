/**
 * The admin add and edit forms are described as lists of fields, so one simple editor serves places,
 * guides, foods and breeds. Each field reads from and writes to a path in the form the API sends,
 * such as "details.source_url". What the form does not show (such as a vet's review) is kept as it was.
 */
export type FieldType =
  | 'text'
  | 'textarea'
  | 'number'
  | 'checkbox'
  | 'date'
  | 'select'
  /** A list of words, one per line. */
  | 'lines'
  /** Sources: one per line, "title | https://... | date". */
  | 'sources'
  /** Breed health: one per line, "DISEASE | name | note". */
  | 'health'
  /** Opening hours: one line per day, "mon 09:00-13:00, 16:00-20:00". */
  | 'hours'

export type Field = {
  path: string
  label: string
  type: FieldType
  options?: string[]
  required?: boolean
  hint?: string
  /** An HTML pattern the box checks before sending. */
  pattern?: string
  /** Shown only when this returns true for the form as it is now. */
  when?: (form: Form) => boolean
}

export type Form = Record<string, unknown>

export function read(form: Form, path: string): unknown {
  return path.split('.').reduce<unknown>((value, key) => (value as Form | undefined)?.[key], form)
}

/** A copy of the form with one value changed; the nested objects on the way are copied too. */
export function write(form: Form, path: string, value: unknown): Form {
  const [key, ...rest] = path.split('.')
  if (rest.length === 0) return { ...form, [key]: value }
  return { ...form, [key]: write((form[key] as Form | undefined) ?? {}, rest.join('.'), value) }
}

const DAYS = ['mon', 'tue', 'wed', 'thu', 'fri', 'sat', 'sun']

/** Turns a stored value into the text the box shows. */
export function toText(type: FieldType, value: unknown): string {
  if (value === null || value === undefined) return ''
  switch (type) {
    case 'lines':
      return (value as string[]).join('\n')
    case 'sources':
      return (value as Form[])
        .map((source) => [source.title, source.url, source.date].filter(Boolean).join(' | '))
        .join('\n')
    case 'health':
      return (value as Form[])
        .map((item) => `${item.kind} | ${item.name} | ${item.note ?? ''}`)
        .join('\n')
    case 'hours':
      return DAYS.filter((day) => (value as Form)[day])
        .map(
          (day) =>
            `${day} ${((value as Record<string, string[][]>)[day] ?? []).map((range) => range.join('-')).join(', ')}`,
        )
        .join('\n')
    default:
      return String(value)
  }
}

const lines = (text: string) =>
  text
    .split('\n')
    .map((line) => line.trim())
    .filter(Boolean)

const parts = (line: string) => line.split('|').map((part) => part.trim())

/** Turns what was typed back into the value the API takes. */
export function fromText(type: FieldType, text: string): unknown {
  switch (type) {
    case 'number':
      return text.trim() === '' ? null : Number(text)
    case 'lines':
      return lines(text)
    case 'sources':
      return lines(text).map((line) => {
        const [title, url, date] = parts(line)
        // "https://..." alone is fine too.
        return url ? { title, url, date: date ?? '' } : { title: title, url: title, date: '' }
      })
    case 'health':
      return lines(text).map((line) => {
        const [kind, name, note] = parts(line)
        return { kind: kind.toUpperCase(), name: name ?? '', note: note ?? '' }
      })
    case 'hours':
      return Object.fromEntries(
        lines(text).map((line) => {
          const [day, ...rest] = line.split(/\s+/)
          const ranges = rest
            .join(' ')
            .split(',')
            .map((range) => range.trim())
            .filter(Boolean)
            .map((range) => range.split('-').map((time) => time.trim()))
          return [day.toLowerCase().slice(0, 3), ranges]
        }),
      )
    case 'textarea':
      return text
    default:
      return text.trim() === '' ? null : text.trim()
  }
}
