import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { DogHead } from '../components/Logo'
import { Link, useParams } from 'react-router'
import { Notice, SampleNotice, Tabs } from '../components/ui'
import { loadBreed } from '../data/breeds'

const TABS = ['overview', 'health', 'food', 'care', 'india'] as const
type Tab = (typeof TABS)[number]

export default function BreedPage() {
  const { t } = useTranslation()
  const { slug = '' } = useParams()
  const [tab, setTab] = useState<Tab>('overview')
  const breed = useQuery({ queryKey: ['breed', slug], queryFn: () => loadBreed(slug) })

  if (breed.isPending) return <p role="status">{t('common.loading')}</p>
  if (!breed.data) return <p>{t('common.notFound')}</p>
  const item = breed.data

  const facts = [
    [t('breeds.facts.size'), t(`breeds.size.${item.size}`)],
    [
      t('breeds.facts.weight'),
      t('breeds.facts.kg', { min: item.weightKg[0], max: item.weightKg[1] }),
    ],
    [
      t('breeds.facts.life'),
      t('breeds.facts.years', { min: item.lifespanYears[0], max: item.lifespanYears[1] }),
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
      <div
        className="relative mb-6 h-44 overflow-hidden rounded-3xl sm:h-56"
        style={{ background: item.tone }}
      >
        <DogHead className="absolute right-8 -bottom-10 h-56 text-ink opacity-15" />
      </div>
      <h1 className="display text-4xl sm:text-5xl">{item.name}</h1>
      <p className="mt-1 mb-6 text-lg text-muted">{item.tagline}</p>
      <SampleNotice />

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
                <p className="font-semibold">{entry.name}</p>
                <p className="text-base text-muted">{entry.note}</p>
              </li>
            ))}
          </ul>
        ) : (
          <p>{item[tab]}</p>
        )}
      </div>

      <Notice kind="info" className="mt-8">
        <p className="font-semibold">{t('breeds.adoptHeading')}</p>
        <p>{t('breeds.adoptText')}</p>
      </Notice>
    </article>
  )
}
