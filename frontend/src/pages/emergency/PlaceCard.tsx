import { useTranslation } from 'react-i18next'

export type Place = {
  slug: string
  name: string
  area: string | null
  address: string | null
  latitude: number | null
  longitude: number | null
  phones: string[]
  whatsapp: string | null
  website: string | null
  is24x7: boolean
  openNow: boolean | null
  verified: boolean
  verifiedAt: string | null
  note: string | null
  sourceUrl: string | null
}

// Big enough to tap with a thumb, in a hurry.
const BUTTON = 'flex min-h-12 items-center justify-center rounded-xl px-4 font-semibold'
const PLAIN = `${BUTTON} border border-line text-primary`

/** A phone number as a link: spaces and brackets are for reading, not for dialling. */
const dial = (number: string) => number.replace(/[^\d+]/g, '')

function directions(place: Place) {
  const where =
    place.latitude !== null && place.longitude !== null
      ? `${place.latitude},${place.longitude}`
      : [place.name, place.address, place.area].filter(Boolean).join(', ')
  return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(where)}`
}

/** `first` marks the one contact to try first: only its call button gets the accent colour. */
export default function PlaceCard({ place, first }: { place: Place; first: boolean }) {
  const { t } = useTranslation()
  const call = first ? `${BUTTON} bg-accent text-on-accent` : `${BUTTON} bg-primary text-on-primary`

  return (
    <li className="space-y-2 rounded-2xl bg-surface p-4 ring-1 ring-hairline">
      <h3 className="text-lg font-bold">{place.name}</h3>
      <p className="font-medium">{opening(place, t)}</p>
      {(place.address || place.area) && (
        <p className="text-muted">{[place.address, place.area].filter(Boolean).join(', ')}</p>
      )}
      {place.note && <p>{place.note}</p>}

      <div className="flex flex-wrap gap-2">
        {place.phones.map((number) => (
          <a key={number} href={`tel:${dial(number)}`} className={call}>
            {t('emergency.call', { number })}
          </a>
        ))}
        {place.whatsapp && (
          <a
            href={`https://wa.me/${dial(place.whatsapp).replace('+', '')}`}
            className={PLAIN}
            aria-label={t('emergency.whatsappTo', { name: place.name })}
          >
            {t('emergency.whatsapp')}
          </a>
        )}
        {(place.address || place.latitude !== null) && (
          <a
            href={directions(place)}
            className={PLAIN}
            target="_blank"
            rel="noreferrer"
            aria-label={t('emergency.directionsTo', { name: place.name })}
          >
            {t('emergency.directions')}
          </a>
        )}
        {place.website && (
          <a href={place.website} className={PLAIN} target="_blank" rel="noreferrer">
            {t('emergency.website')}
          </a>
        )}
      </div>

      {place.verified && place.verifiedAt ? (
        <p className="rounded-xl bg-ok-soft px-3 py-1 text-sm text-ok-ink">
          ✓ {t('emergency.checked', { date: day(place.verifiedAt) })}
        </p>
      ) : (
        <p className="rounded-xl bg-warn-soft px-3 text-sm text-warn-ink">
          ⚠ {t('emergency.unchecked')}
          {place.sourceUrl && (
            <>
              {' · '}
              <a
                href={place.sourceUrl}
                className="inline-block py-3 underline"
                target="_blank"
                rel="noreferrer"
              >
                {t('emergency.source')}
              </a>
            </>
          )}
        </p>
      )}
    </li>
  )
}

/** Unknown hours are said to be unknown: never guess that a place is open. */
function opening(place: Place, t: (key: string) => string) {
  // Hours nobody at Dog World has checked are only what a source says.
  if (!place.verified && place.is24x7) return t('emergency.allDayReported')
  if (!place.verified && place.openNow) return t('emergency.openReported')
  if (place.is24x7) return t('emergency.allDay')
  if (place.openNow === null) return t('emergency.hoursUnknown')
  return place.openNow ? t('emergency.open') : t('emergency.closed')
}

const day = (time: string) =>
  new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium', timeZone: 'Asia/Kolkata' }).format(
    new Date(time),
  )
