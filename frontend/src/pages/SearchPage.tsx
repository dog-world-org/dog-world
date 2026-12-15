import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link, useSearchParams } from 'react-router'
import SearchBox from '../components/SearchBox'
import { search } from '../data/search'
import VerdictBadge from './food/Verdict'
import type { Verdict } from '../data/foods'

/** Results grouped by kind: first aid first, because a worried person may be searching. */
export default function SearchPage() {
  const { t } = useTranslation()
  const [params] = useSearchParams()
  const words = params.get('q') ?? ''
  const results = useQuery({
    queryKey: ['search', words],
    queryFn: () => search(words),
    enabled: Boolean(words),
  })
  const data = results.data
  const total = data
    ? data.firstAid.length + data.foods.length + data.breeds.length + data.places.length
    : 0

  return (
    <>
      <h1 className="display mb-4 text-4xl">{t('search.heading')}</h1>
      <div className="mb-6">
        <SearchBox key={words} start={words} />
      </div>
      {words && data && (
        <p role="status" className="mb-4 text-muted">
          {t('search.count', { count: total, words })}
        </p>
      )}
      {data && (
        <div className="space-y-8">
          <Group
            title={t('nav.firstAid.label')}
            items={data.firstAid.map((item) => ({
              key: item.slug,
              to: `/first-aid/${item.slug}`,
              title: item.title,
              about: item.summary,
            }))}
          />
          <Group
            title={t('nav.foodChecker.label')}
            items={data.foods.map((item) => ({
              key: item.slug,
              to: `/is-it-safe`,
              title: item.name,
              badge: item.verdict as Verdict,
            }))}
          />
          <Group
            title={t('nav.breeds.label')}
            items={data.breeds.map((item) => ({
              key: item.slug,
              to: `/breeds/${item.slug}`,
              title: item.name,
              about: item.tagline,
            }))}
          />
          <Group
            title={t('nav.directory.label')}
            items={data.places.map((item) => ({
              key: item.slug,
              to: `/directory/${item.slug}`,
              title: item.name,
              about: item.area ?? '',
            }))}
          />
        </div>
      )}
    </>
  )
}

type Item = { key: string; to: string; title: string; about?: string; badge?: Verdict }

function Group({ title, items }: { title: string; items: Item[] }) {
  if (items.length === 0) return null
  return (
    <section>
      <h2 className="mb-2 text-xl font-bold">{title}</h2>
      <ul className="divide-y divide-hairline rounded-2xl bg-surface ring-1 ring-hairline">
        {items.map((item) => (
          <li key={item.key}>
            <Link
              to={item.to}
              className="flex min-h-14 items-center justify-between gap-3 px-4 py-3 hover:bg-primary-soft"
            >
              <span>
                <span className="block font-semibold">{item.title}</span>
                {item.about && <span className="block text-sm text-muted">{item.about}</span>}
              </span>
              {item.badge && <VerdictBadge verdict={item.badge} />}
            </Link>
          </li>
        ))}
      </ul>
    </section>
  )
}
