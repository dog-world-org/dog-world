import { useQuery } from '@tanstack/react-query'
import { Clock, List, Map, MapPinned, Phone } from 'lucide-react'
import { Link } from 'react-router'
import { PLAIN } from '../components/styles'
import { lazy, Suspense, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { LoadFailed, Notice, PageHeader } from '../components/ui'
import { loadSpots } from '../data/feedingSpots'

const PlaceMap = lazy(() => import('./directory/PlaceMap'))

/** Only spots an approving local body has named (GBA in Bengaluru). Grouped by ward. */
export default function FeedingSpotsPage() {
  const { t } = useTranslation()
  const [view, setView] = useState<'list' | 'map'>('list')
  const spots = useQuery({ queryKey: ['spots'], queryFn: loadSpots })

  return (
    <>
      <PageHeader icon={MapPinned} title={t('spots.heading')} intro={t('spots.intro')} />
      <Notice kind="info" className="mb-6">
        <p>{t('spots.official')}</p>
      </Notice>

      {spots.isPending && <p role="status">{t('common.loading')}</p>}
      {spots.isError && <LoadFailed onRetry={() => spots.refetch()} />}
      {spots.data?.length === 0 && (
        <div className="space-y-3 rounded-2xl bg-surface p-4 ring-1 ring-hairline">
          <p>{t('spots.noneYet')}</p>
          <div className="flex flex-wrap gap-2">
            <a href="tel:1533" className={PLAIN}>
              <Phone aria-hidden size={18} /> {t('street.call1533')}
            </a>
            <Link to="/street-dogs" className={PLAIN}>
              {t('spots.yourRights')}
            </Link>
          </div>
        </div>
      )}
      {Boolean(spots.data?.length) && (
        <>
          <div
            className="mb-4 inline-flex rounded-xl bg-surface p-1 ring-1 ring-hairline"
            role="group"
            aria-label={t('directory.view')}
          >
            {(['list', 'map'] as const).map((option) => {
              const Icon = option === 'list' ? List : Map
              return (
                <button
                  key={option}
                  type="button"
                  aria-pressed={view === option}
                  onClick={() => setView(option)}
                  className={`inline-flex min-h-10 items-center gap-1.5 rounded-lg px-3 font-semibold ${
                    view === option ? 'bg-primary text-on-primary' : 'text-muted'
                  }`}
                >
                  <Icon aria-hidden size={18} /> {t(`directory.${option}`)}
                </button>
              )
            })}
          </div>

          {view === 'map' ? (
            <Suspense fallback={<p role="status">{t('common.loading')}</p>}>
              <PlaceMap
                pins={(spots.data ?? []).map((spot) => ({
                  ...spot,
                  href: '/street-dogs/feeding-spots',
                  label: spot.ward,
                }))}
              />
            </Suspense>
          ) : (
            <ul className="grid gap-3 sm:grid-cols-2">
              {spots.data?.map((spot) => (
                <li key={spot.slug} className="rounded-2xl bg-surface p-4 ring-1 ring-hairline">
                  <p className="text-sm font-medium text-primary-ink">{spot.ward}</p>
                  <h2 className="text-lg font-bold">{spot.name}</h2>
                  <p className="text-muted">{spot.landmark}</p>
                  <p className="mt-1 flex items-center gap-1.5 font-medium">
                    <Clock aria-hidden size={16} /> {spot.times}
                  </p>
                  <p className="mt-2 text-sm text-muted">
                    {t('spots.approvedBy', { body: spot.approvedBy, date: spot.sourceDate })}
                  </p>
                </li>
              ))}
            </ul>
          )}
        </>
      )}
      <p className="mt-6 text-muted">{t('spots.missing')}</p>
    </>
  )
}
