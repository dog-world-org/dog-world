import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { loadGuides } from '../data/firstAid'
import { readReply } from '../api'
import { isAfterHours } from './emergency/afterHours'
import PlaceCard, { type Place } from './emergency/PlaceCard'

type Emergency = { city: string; hospitals: Place[]; rescue: Place[]; helplines: Place[] }

const SECTIONS = ['hospitals', 'rescue', 'helplines'] as const

/** Open to everyone. All contacts come from the database; the warning on top needs no server. */
export default function EmergencyPage() {
  const { t } = useTranslation()
  const contacts = useQuery({
    queryKey: ['emergency'],
    queryFn: async () => readReply<Emergency>(await fetch('/api/v1/emergency')),
    retry: 1,
  })
  // The five urgent guides, one tap away while help is on the way. Only vet-checked guides are shown.
  const guides = useQuery({ queryKey: ['guides'], queryFn: loadGuides, retry: 1 })
  const topGuides = (guides.data ?? []).filter((guide) => guide.urgent).slice(0, 5)
  const firstSection = SECTIONS.find((section) => contacts.data?.[section].length)
  const allNight = isAfterHours(new Date())
    ? (contacts.data?.hospitals ?? []).filter((place) => place.is24x7).slice(0, 3)
    : []

  return (
    <div className="space-y-6">
      <h1 className="display text-4xl">{t('emergency.heading')}</h1>
      <p className="rounded-2xl border-2 border-danger bg-danger-soft p-4 text-lg font-semibold text-danger-ink">
        ⚠ {t('emergency.urgent')}
      </p>
      <nav aria-label={t('emergency.jump')} className="-mx-4 flex gap-2 overflow-x-auto px-4">
        {SECTIONS.map((section) => (
          <a
            key={section}
            href={`#${section}`}
            className="inline-flex min-h-11 shrink-0 items-center rounded-full bg-primary-soft px-4 font-semibold text-primary-ink"
          >
            {t(`emergency.${section}`)}
          </a>
        ))}
      </nav>
      {/* Below the jump links, so they do not move when the list arrives. */}
      {allNight.length > 0 && (
        <section
          aria-labelledby="night"
          className="rounded-2xl bg-primary-deep p-4 text-on-primary-deep"
        >
          <h2 id="night" className="text-lg font-bold">
            {t('emergency.afterHours')}
          </h2>
          <p className="mb-3 opacity-90">{t('emergency.afterHoursText')}</p>
          <ul className="space-y-2">
            {allNight.map((place) => (
              <li key={place.slug}>
                <a
                  href={`tel:${place.phones[0]?.replace(/[^\d+]/g, '')}`}
                  className="flex min-h-12 items-center justify-between gap-3 rounded-xl bg-on-primary-deep px-4 font-semibold text-primary-deep"
                >
                  <span>{place.name}</span>
                  <span>{place.phones[0]}</span>
                </a>
                {!place.verified && (
                  <p className="mt-1 text-sm opacity-90">{t('emergency.afterHoursUnchecked')}</p>
                )}
              </li>
            ))}
          </ul>
        </section>
      )}
      {contacts.isPending && <p role="status">{t('emergency.loading')}</p>}
      {contacts.isError && <p role="alert">{t('emergency.failed')}</p>}
      {contacts.data &&
        SECTIONS.map((section) => (
          <section key={section} aria-labelledby={section} className="scroll-mt-24 space-y-3">
            <h2 id={section} className="display text-2xl">
              {t(`emergency.${section}`)}
            </h2>
            {contacts.data[section].length === 0 ? (
              <p className="text-muted">{t('emergency.none', { city: contacts.data.city })}</p>
            ) : (
              <ul className="space-y-3">
                {contacts.data[section].map((place, index) => (
                  <PlaceCard
                    key={place.slug}
                    place={place}
                    first={section === firstSection && index === 0}
                  />
                ))}
              </ul>
            )}
          </section>
        ))}
      {/* After the numbers, so nothing above them moves when the guides load. */}
      {topGuides.length > 0 && (
        <section
          aria-labelledby="while"
          className="rounded-2xl bg-surface p-4 ring-1 ring-hairline"
        >
          <h2 id="while" className="mb-2 font-bold">
            {t('emergency.whileYouWait')}
          </h2>
          <ul className="flex flex-wrap gap-2">
            {topGuides.map((guide) => (
              <li key={guide.slug}>
                <Link
                  to={`/first-aid/${guide.slug}`}
                  className="inline-flex min-h-11 items-center rounded-xl px-3 font-semibold text-primary ring-1 ring-line"
                >
                  {guide.title}
                </Link>
              </li>
            ))}
          </ul>
        </section>
      )}
    </div>
  )
}
