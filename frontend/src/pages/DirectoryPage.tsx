import { useQuery } from '@tanstack/react-query'
import { List, Map, Stethoscope } from 'lucide-react'
import { lazy, Suspense, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Chip, ListStatus, PageHeader } from '../components/ui'
import {
  distanceKm,
  loadPlaces,
  openNow,
  PLACE_TYPES,
  type Place,
  type PlaceType,
} from '../data/directory'
import PlaceSummary from './directory/PlaceSummary'

const PlaceMap = lazy(() => import('./directory/PlaceMap'))

type Here = { lat: number; lng: number }

const openRank = (place: Place, now: Date) =>
  ({ true: 0, null: 1, false: 2 })[String(openNow(place, now)) as 'true' | 'null' | 'false']

/** Vets, rescue groups, ambulances and helplines: list or map, with filters and "near me". */
export default function DirectoryPage() {
  const { t } = useTranslation()
  const [view, setView] = useState<'list' | 'map'>('list')
  const [type, setType] = useState<PlaceType | null>(null)
  const [onlyOpen, setOnlyOpen] = useState(false)
  const [allDay, setAllDay] = useState(false)
  const [here, setHere] = useState<Here | null>(null)
  const [locating, setLocating] = useState<'idle' | 'busy' | 'failed'>('idle')
  const places = useQuery({ queryKey: ['places'], queryFn: loadPlaces })
  const now = new Date()

  const findMe = () => {
    setLocating('busy')
    navigator.geolocation.getCurrentPosition(
      (spot) => {
        setHere({ lat: spot.coords.latitude, lng: spot.coords.longitude })
        setLocating('idle')
      },
      () => setLocating('failed'),
      { timeout: 10000 },
    )
  }

  const shown = (places.data ?? [])
    .filter((place) => !type || place.type === type)
    .filter((place) => !onlyOpen || openNow(place, now) === true)
    .filter((place) => !allDay || place.is24x7)
    .map((place) => ({
      place,
      km:
        here && place.latitude !== null && place.longitude !== null
          ? distanceKm(here, { lat: place.latitude, lng: place.longitude })
          : undefined,
    }))
    // Nearest first when we know where you are; otherwise places open now come before unknown hours,
    // and closed ones last, so a person in a hurry sees who will answer first.
    .sort(
      (a, b) =>
        (a.km ?? 0) - (b.km ?? 0) ||
        openRank(a.place, now) - openRank(b.place, now) ||
        a.place.name.localeCompare(b.place.name),
    )

  return (
    <>
      <PageHeader icon={Stethoscope} title={t('directory.heading')} intro={t('directory.intro')} />

      <div className="mb-3 flex flex-wrap items-center gap-2">
        <div
          className="inline-flex rounded-xl bg-surface p-1 ring-1 ring-hairline"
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
        <button
          type="button"
          onClick={findMe}
          disabled={locating === 'busy'}
          className="min-h-11 rounded-xl px-3 font-semibold text-primary underline disabled:opacity-60"
        >
          {here ? t('directory.nearYou') : t('directory.nearMe')}
        </button>
        {locating === 'failed' && (
          <p role="alert" className="text-sm text-danger-ink">
            {t('directory.noLocation')}
          </p>
        )}
      </div>

      <div
        className="-mx-4 mb-4 flex gap-2 overflow-x-auto px-4 pb-1"
        role="group"
        aria-label={t('directory.filters')}
      >
        <Chip on={onlyOpen} onClick={() => setOnlyOpen(!onlyOpen)}>
          {t('directory.filterOpen')}
        </Chip>
        <Chip on={allDay} onClick={() => setAllDay(!allDay)}>
          {t('directory.filter24')}
        </Chip>
        {PLACE_TYPES.map((option) => (
          <Chip
            key={option}
            on={type === option}
            onClick={() => setType(type === option ? null : option)}
          >
            {t(`directory.typesPlural.${option}`)}
          </Chip>
        ))}
      </div>

      <ListStatus query={places} />
      {places.data && (
        <p role="status" className="mb-3 text-sm text-muted">
          {t('directory.count', { count: shown.length })}
        </p>
      )}

      {view === 'map' ? (
        <Suspense fallback={<p role="status">{t('common.loading')}</p>}>
          <PlaceMap
            pins={shown.flatMap(({ place }) =>
              place.latitude !== null && place.longitude !== null
                ? [
                    {
                      slug: place.slug,
                      name: place.name,
                      latitude: place.latitude,
                      longitude: place.longitude,
                      href: `/directory/${place.slug}`,
                      label: place.area ?? undefined,
                    },
                  ]
                : [],
            )}
          />
        </Suspense>
      ) : (
        <ul className="grid gap-3 lg:grid-cols-2">
          {shown.map(({ place, km }) => (
            <PlaceSummary key={place.slug} place={place} now={now} km={km} />
          ))}
        </ul>
      )}
    </>
  )
}
