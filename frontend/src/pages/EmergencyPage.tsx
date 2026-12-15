import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { readReply } from '../api'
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
  const firstSection = SECTIONS.find((section) => contacts.data?.[section].length)

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">{t('emergency.heading')}</h1>
      <p className="rounded-lg bg-danger-soft p-4 font-semibold text-danger-ink">
        ⚠ {t('emergency.urgent')}
      </p>
      {contacts.isPending && <p role="status">{t('emergency.loading')}</p>}
      {contacts.isError && <p role="alert">{t('emergency.failed')}</p>}
      {contacts.data &&
        SECTIONS.map((section) => (
          <section key={section} aria-labelledby={section} className="space-y-3">
            <h2 id={section} className="text-xl font-semibold">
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
    </div>
  )
}
