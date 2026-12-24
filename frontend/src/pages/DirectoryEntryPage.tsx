import { useQuery } from '@tanstack/react-query'
import { Globe, MapPin, MessageCircle, Navigation, Phone } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, useParams } from 'react-router'
import { CheckedBadge, Notice } from '../components/ui'
import { dial, PLAIN, PRIMARY } from '../components/styles'
import { DAY_ORDER, directions, loadPlace } from '../data/directory'
import { OpenState } from './directory/PlaceSummary'
import NotFoundPage from './NotFoundPage'
import ReportProblem from '../components/ReportProblem'
import SaveButton from '../components/SaveButton'

export default function DirectoryEntryPage() {
  const { t } = useTranslation()
  const { slug = '' } = useParams()
  const place = useQuery({ queryKey: ['place', slug], queryFn: () => loadPlace(slug) })

  if (place.isPending) return <p role="status">{t('common.loading')}</p>
  if (!place.data) return <NotFoundPage />
  const details = place.data
  const item = details.entry
  const hasHours = Object.keys(item.hours).length > 0

  return (
    <article className="mx-auto max-w-2xl">
      <Link to="/directory" className="mb-2 inline-flex min-h-11 items-center text-primary">
        {t('directory.back')}
      </Link>
      <div className="mb-2 flex flex-wrap items-center gap-2">
        <span className="rounded-full bg-primary-soft px-2.5 py-0.5 text-sm font-medium text-primary-ink">
          {t(`directory.types.${item.type}`)}
        </span>
        <CheckedBadge checked={item.verified} />
      </div>
      <h1 className="display text-4xl">{item.name}</h1>
      {(item.address || item.area) && (
        <p className="mt-2 flex gap-1.5 text-muted">
          <MapPin aria-hidden size={18} className="mt-1 shrink-0" /> {item.address ?? item.area}
        </p>
      )}
      <div className="mt-3">
        <SaveButton item={{ type: 'PLACE', slug: item.slug, title: item.name }} />
      </div>
      <div className="mt-2 mb-6">
        <OpenState place={item} now={new Date()} />
      </div>

      <div className="mb-6 flex flex-wrap gap-2">
        {item.phones.map((number) => (
          <a key={number} href={`tel:${dial(number)}`} className={PRIMARY}>
            <Phone aria-hidden size={18} /> {t('emergency.call', { number })}
          </a>
        ))}
        {item.whatsapp && (
          <a href={`https://wa.me/${dial(item.whatsapp).replace('+', '')}`} className={PLAIN}>
            <MessageCircle aria-hidden size={18} /> {t('emergency.whatsapp')}
          </a>
        )}
        <a href={directions(item)} target="_blank" rel="noreferrer" className={PLAIN}>
          <Navigation aria-hidden size={18} /> {t('emergency.directions')}
        </a>
        {item.website && (
          <a href={item.website} target="_blank" rel="noreferrer" className={PLAIN}>
            <Globe aria-hidden size={18} /> {t('emergency.website')}
          </a>
        )}
      </div>

      {item.note && (
        <Notice kind="info" className="mb-6">
          <p>{item.note}</p>
        </Notice>
      )}

      <section aria-labelledby="hours" className="mb-6">
        <h2 id="hours" className="mb-2 text-xl font-bold">
          {t('directory.hours')}
        </h2>
        {item.is24x7 ? (
          <p>{t(item.verified ? 'directory.allDay' : 'directory.allDayReported')}</p>
        ) : hasHours ? (
          <dl className="grid max-w-xs grid-cols-[auto_1fr] gap-x-6 gap-y-1">
            {DAY_ORDER.map((day) => (
              <div key={day} className="contents">
                <dt className="font-medium">{t(`days.${day}`)}</dt>
                <dd>
                  {item.hours[day]?.map(([from, to]) => `${from}–${to}`).join(', ') ??
                    t('directory.closedToday')}
                </dd>
              </div>
            ))}
          </dl>
        ) : (
          <p className="text-muted">{t('directory.hoursUnknown')}</p>
        )}
      </section>

      {details.services.length > 0 && (
        <section aria-labelledby="services" className="mb-6">
          <h2 id="services" className="mb-2 text-xl font-bold">
            {t('directory.services')}
          </h2>
          <ul className="flex flex-wrap gap-2">
            {details.services.map((service) => (
              <li key={service} className="rounded-full bg-surface px-3 py-1 ring-1 ring-hairline">
                {service}
              </li>
            ))}
          </ul>
        </section>
      )}
      {details.email && (
        <p className="mb-6">
          <a href={`mailto:${details.email}`} className="font-semibold text-primary underline">
            {details.email}
          </a>
        </p>
      )}

      <section className="space-y-2 border-t border-hairline pt-4 text-sm text-muted">
        {item.verified && item.verifiedAt && (
          <p>
            {t('directory.checkedOn', {
              date: new Date(item.verifiedAt).toLocaleDateString('en-IN', {
                timeZone: 'Asia/Kolkata',
              }),
              how: details.verifyMethod ? t(`admin.methods.${details.verifyMethod}`) : '',
            })}
          </p>
        )}
        {item.locationApprox && <p>{t('directory.locationApprox')}</p>}
        {item.sourceUrl && (
          <p>
            {t('directory.source')}{' '}
            <a href={item.sourceUrl} target="_blank" rel="noreferrer" className="underline">
              {new URL(item.sourceUrl).hostname}
            </a>
            {item.sourceDate && ` (${item.sourceDate})`}
          </p>
        )}
        <ReportProblem target="PLACE" label={`${item.name} (${item.slug})`} />
      </section>
    </article>
  )
}
