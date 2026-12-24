import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { DogHead } from '../components/Logo'
import { Link, useParams } from 'react-router'
import { LoadFailed, Notice, ReviewFooter, Tabs } from '../components/ui'
import NotFoundPage from './NotFoundPage'
import ReportProblem from '../components/ReportProblem'
import { loadBreed, rangeText, type Breed } from '../data/breeds'
import SaveButton from '../components/SaveButton'

const TABS = ['overview', 'health', 'food', 'care', 'india'] as const
type Tab = (typeof TABS)[number]

export default function BreedPage() {
  const { t } = useTranslation()
  const { slug = '' } = useParams()
  const [tab, setTab] = useState<Tab>('overview')
  const breed = useQuery({ queryKey: ['breed', slug], queryFn: () => loadBreed(slug) })

  if (breed.isPending) return <p role="status">{t('common.loading')}</p>
  if (breed.isError) return <LoadFailed onRetry={() => breed.refetch()} />
  if (!breed.data) return <NotFoundPage />
  const item = breed.data

  const facts = [
    [t('breeds.facts.size'), t(`breeds.size.${item.size}`)],
    [
      t('breeds.facts.weight'),
      rangeText(item.weightKg)
        ? t('breeds.facts.kgRange', { range: rangeText(item.weightKg) })
        : t('breeds.facts.unknown'),
    ],
    [
      t('breeds.facts.life'),
      rangeText(item.lifespanYears)
        ? t('breeds.facts.yearsRange', { range: rangeText(item.lifespanYears) })
        : t('breeds.facts.unknown'),
    ],
    [t('breeds.facts.energy'), t(`breeds.level.${item.energy}`)],
    [t('breeds.facts.heat'), t(`breeds.level.${item.heat}`)],
    [t('breeds.facts.apartment'), t(item.apartment ? 'common.yes' : 'common.no')],
  ]

  return (
    <article>
      <Link to="/breeds" className="mb-2 inline-flex min-h-11 items-center text-primary">
        {t('breeds.back')}
      </Link>
      {item.photos.length > 0 ? (
        <BreedPhotos photos={item.photos} />
      ) : (
        <div
          className="relative mb-6 h-44 overflow-hidden rounded-3xl sm:h-56"
          style={{ background: item.tone }}
        >
          <DogHead className="absolute right-8 -bottom-10 h-56 text-ink opacity-15" />
        </div>
      )}
      <h1 className="display text-4xl sm:text-5xl">{item.name}</h1>
      <p className="mt-1 text-lg text-muted">{item.tagline}</p>
      <div className="mt-3 mb-6">
        <SaveButton item={{ type: 'BREED', slug: item.slug, title: item.name }} />
      </div>

      <dl className="mb-8 grid grid-cols-2 gap-px overflow-hidden rounded-2xl bg-hairline ring-1 ring-hairline sm:grid-cols-3">
        {facts.map(([term, value]) => (
          <div key={term} className="bg-surface p-4">
            <dt className="text-sm text-muted">{term}</dt>
            <dd className="font-semibold">{value}</dd>
          </div>
        ))}
      </dl>

      <Tabs
        label={t('breeds.tabsLabel')}
        tabs={TABS.map((id) => ({ id, label: t(`breeds.tabs.${id}`) }))}
        current={tab}
        onChange={setTab}
      />
      <div role="tabpanel" className="mt-4 max-w-prose text-lg">
        {tab === 'health' ? (
          <ul className="space-y-3">
            {item.health.map((entry) => (
              <li key={entry.name} className="rounded-xl bg-surface p-4 ring-1 ring-hairline">
                <p className="font-semibold">
                  {entry.name}{' '}
                  <span className="text-sm font-normal text-muted">
                    ({t(`breeds.healthKind.${entry.kind}`)})
                  </span>
                </p>
                <p className="text-base text-muted">{entry.note}</p>
              </li>
            ))}
          </ul>
        ) : (
          item[tab].split(/\n\s*\n/).map((paragraph) => (
            <p key={paragraph} className="mb-3">
              {paragraph}
            </p>
          ))
        )}
      </div>

      <Notice kind="info" className="mt-8">
        <p className="font-semibold">{t('breeds.adoptHeading')}</p>
        <p>{t('breeds.adoptText')}</p>
      </Notice>
      <ReviewFooter reviewer={item.reviewer} inReview={item.inReview} sources={item.sources} />
      <div className="mt-2 text-sm">
        <ReportProblem target="BREED" label={`${item.name} (${item.slug})`} />
      </div>
    </article>
  )
}

/** The first photo large, any others in a row below; each names the NGO that shared it. */
function BreedPhotos({ photos }: { photos: Breed['photos'] }) {
  const { t } = useTranslation()
  const [first, ...more] = photos
  return (
    <div className="mb-6 space-y-2">
      <figure>
        <img
          src={first.url}
          alt={first.alt}
          className="h-56 w-full rounded-3xl object-cover sm:h-72"
          loading="eager"
        />
        <figcaption className="mt-1 text-sm text-muted">
          {t('breeds.photoCredit', { credit: first.credit })}
        </figcaption>
      </figure>
      {more.length > 0 && (
        <ul className="flex gap-2 overflow-x-auto">
          {more.map((photo) => (
            <li key={photo.url} className="shrink-0">
              <figure>
                <img
                  src={photo.url}
                  alt={photo.alt}
                  loading="lazy"
                  className="h-28 w-40 rounded-2xl object-cover"
                />
                <figcaption className="mt-1 text-xs text-muted">
                  {t('breeds.photoCredit', { credit: photo.credit })}
                </figcaption>
              </figure>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
