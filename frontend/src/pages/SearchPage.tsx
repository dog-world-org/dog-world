import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link, useSearchParams } from 'react-router'
import SearchBox from '../components/SearchBox'
import { LoadFailed } from '../components/ui'
import { groupResults, search } from '../data/search'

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
  const groups = results.data ? groupResults(results.data) : null
  const order = ['firstAid', 'foods', 'breeds', 'guides', 'places'] as const

  return (
    <>
      <h1 className="display mb-4 text-4xl">{t('search.heading')}</h1>
      <div className="mb-6">
        <SearchBox key={words} start={words} />
      </div>
      {words && results.isPending && <p role="status">{t('common.loading')}</p>}
      {results.isError && <LoadFailed onRetry={() => results.refetch()} />}
      {words && results.data && (
        <p role="status" className="mb-4 text-muted">
          {t('search.count', { count: results.data.length, words })}
        </p>
      )}
      {groups && (
        <div className="space-y-8">
          {order.map((name) => (
            <Group
              key={name}
              title={t(`search.groups.${name}`)}
              items={groups[name].map((item) => ({
                key: `${item.type}-${item.slug}`,
                to: item.url,
                title: item.title,
                about: item.snippet ?? undefined,
              }))}
            />
          ))}
        </div>
      )}
    </>
  )
}

type Item = { key: string; to: string; title: string; about?: string }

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
                {item.about && (
                  <span className="line-clamp-2 block text-sm text-muted">{item.about}</span>
                )}
              </span>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  )
}
