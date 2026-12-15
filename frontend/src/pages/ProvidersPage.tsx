import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { readReply } from '../api'
import ListingCard, { type Listing } from './listings/ListingCard'

type Providers = { city: string; providers: Listing[] }

/** Home groomers (kind "grooming") or home vets (kind "home-vet"). Open to everyone, listed A to Z with no ranking. */
export default function ProvidersPage({ kind }: { kind: 'grooming' | 'home-vet' }) {
  const { t } = useTranslation()
  const list = useQuery({
    queryKey: ['providers', kind],
    queryFn: async () => readReply<Providers>(await fetch(`/api/v1/providers/${kind}`)),
    retry: 1,
  })
  const key = kind === 'grooming' ? 'grooming' : 'homeVet'

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">{t(`${key}.heading`)}</h1>
      <p>{t(`${key}.intro`)}</p>
      <p className="rounded-lg bg-warn-soft p-4 font-semibold text-warn-ink">
        ⚠ {t('providers.notice')}
        {kind === 'home-vet' && ` ${t('providers.vetNotice')}`}
      </p>
      {list.isPending && <p role="status">{t('common.loading')}</p>}
      {list.isError && <p role="alert">{t('providers.failed')}</p>}
      {list.data &&
        (list.data.providers.length === 0 ? (
          <p className="text-muted">{t('providers.none', { city: list.data.city })}</p>
        ) : (
          <>
            <p className="text-sm text-muted">{t('providers.order', { city: list.data.city })}</p>
            <ul className="space-y-3">
              {list.data.providers.map((listing) => (
                <ListingCard key={listing.slug} listing={listing} first={false} />
              ))}
            </ul>
          </>
        ))}
    </div>
  )
}
