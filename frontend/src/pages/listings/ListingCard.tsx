import { useTranslation } from 'react-i18next'

/** One business, organisation or (with their consent) person. The same shape as the server's Listing. */
export type Listing = {
  slug: string
  type: string
  name: string
  area: string | null
  address: string | null
  phones: string[]
  whatsapp: string | null
  email: string | null
  website: string | null
  note: string | null
  priceNote: string | null
  serviceAreas: string[]
  practiceArea: string | null
  enrolmentNo: string | null
  verified: boolean
  verifiedAt: string | null
  sourceUrl: string | null
  sourceDate: string | null
  primary: boolean
}

const BUTTON = 'flex min-h-12 items-center justify-center rounded-xl px-4 font-semibold'
const PLAIN = `${BUTTON} border border-line text-primary`

/** A phone number as a link: spaces and brackets are for reading, not for dialling. */
const dial = (number: string) => number.replace(/[^\d+]/g, '')

/** `first` marks the contact to try first on the page: only its call button gets the accent colour. */
export default function ListingCard({ listing, first }: { listing: Listing; first: boolean }) {
  const { t } = useTranslation()
  const call = first ? `${BUTTON} bg-accent text-on-accent` : `${BUTTON} bg-primary text-on-primary`

  return (
    <li className="space-y-2 rounded-2xl bg-surface p-4 ring-1 ring-hairline">
      <h3 className="text-lg font-semibold">{listing.name}</h3>
      {listing.practiceArea && <p>{listing.practiceArea}</p>}
      {listing.enrolmentNo && (
        <p className="text-muted">{t('listing.enrolment', { number: listing.enrolmentNo })}</p>
      )}
      {(listing.address || listing.area) && (
        <p className="text-muted">{[listing.address, listing.area].filter(Boolean).join(', ')}</p>
      )}
      {listing.note && <p>{listing.note}</p>}
      {listing.priceNote && <p className="font-medium">{listing.priceNote}</p>}
      {listing.serviceAreas.length > 0 && (
        <p className="text-muted">
          {t('listing.areas')}: {listing.serviceAreas.join(', ')}
        </p>
      )}

      <div className="flex flex-wrap gap-2">
        {listing.phones.map((number) => (
          <a key={number} href={`tel:${dial(number)}`} className={call}>
            {t('emergency.call', { number })}
          </a>
        ))}
        {listing.whatsapp && (
          <a href={`https://wa.me/${dial(listing.whatsapp).replace('+', '')}`} className={PLAIN}>
            {t('emergency.whatsapp')}
          </a>
        )}
        {listing.email && (
          <a href={`mailto:${listing.email}`} className={PLAIN}>
            {t('listing.email')}
          </a>
        )}
        {listing.website && (
          <a href={listing.website} className={PLAIN} target="_blank" rel="noreferrer">
            {t('emergency.website')}
          </a>
        )}
      </div>

      {listing.verified && listing.verifiedAt ? (
        <p className="rounded-lg bg-ok-soft p-2 text-sm text-ok-ink">
          ✓ {t('emergency.checked', { date: day(listing.verifiedAt) })}
        </p>
      ) : listing.sourceUrl ? (
        <p className="rounded-lg bg-warn-soft p-2 text-sm text-warn-ink">
          ⚠ {t('listing.unchecked')}
          {listing.sourceDate && ` (${t('listing.found', { date: listing.sourceDate })})`}
          {' · '}
          <a
            href={listing.sourceUrl}
            className="inline-block py-3 underline"
            target="_blank"
            rel="noreferrer"
          >
            {t('listing.source')}
          </a>
        </p>
      ) : null}
    </li>
  )
}

const day = (time: string) =>
  new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium', timeZone: 'Asia/Kolkata' }).format(
    new Date(time),
  )
