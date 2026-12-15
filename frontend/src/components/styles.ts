/** Class names and small helpers shared by many pages. */

export const BUTTON =
  'inline-flex min-h-12 items-center justify-center gap-2 rounded-xl px-4 font-semibold'
export const PRIMARY = `${BUTTON} bg-primary text-on-primary`
export const ACCENT = `${BUTTON} bg-accent text-on-accent`
export const PLAIN = `${BUTTON} border border-line bg-surface text-primary`

/** A phone number as a link: spaces and brackets are for reading, not for dialling. */
export const dial = (number: string) => number.replace(/[^\d+]/g, '')

export const day = (time: string) =>
  new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium', timeZone: 'Asia/Kolkata' }).format(
    new Date(time),
  )
