import { useQuery } from '@tanstack/react-query'
import { PawPrint } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { DogHead } from '../components/Logo'
import { Link } from 'react-router'
import { Chip, ListStatus, PageHeader } from '../components/ui'
import { filterBreeds, loadBreeds, type BreedFilters, type Size } from '../data/breeds'

const SIZES: Size[] = ['small', 'medium', 'large']

export default function BreedsPage() {
  const { t } = useTranslation()
  const [filters, setFilters] = useState<BreedFilters>({})
  const breeds = useQuery({ queryKey: ['breeds'], queryFn: loadBreeds })
  const list = filterBreeds(breeds.data ?? [], filters)
  const toggle = (key: 'heat' | 'apartment' | 'indian') =>
    setFilters({ ...filters, [key]: !filters[key] })

  return (
    <>
      <PageHeader icon={PawPrint} title={t('breeds.heading')} intro={t('breeds.intro')} />
      <ListStatus query={breeds} />
      <div
        className="-mx-4 mb-6 flex gap-2 overflow-x-auto px-4 pb-1"
        role="group"
        aria-label={t('breeds.filters')}
      >
        <Chip on={Boolean(filters.indian)} onClick={() => toggle('indian')}>
          {t('breeds.indian')}
        </Chip>
        <Chip on={Boolean(filters.heat)} onClick={() => toggle('heat')}>
          {t('breeds.heat')}
        </Chip>
        <Chip on={Boolean(filters.apartment)} onClick={() => toggle('apartment')}>
          {t('breeds.apartment')}
        </Chip>
        {SIZES.map((size) => (
          <Chip
            key={size}
            on={filters.size === size}
            onClick={() =>
              setFilters({ ...filters, size: filters.size === size ? undefined : size })
            }
          >
            {t(`breeds.size.${size}`)}
          </Chip>
        ))}
      </div>

      <p role="status" className="mb-3 text-sm text-muted">
        {t('breeds.count', { count: list.length })}
      </p>
      <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {list.map((breed) => (
          <li key={breed.slug}>
            <Link
              to={`/breeds/${breed.slug}`}
              className="block h-full overflow-hidden rounded-2xl bg-surface ring-1 ring-hairline hover:ring-primary"
            >
              <div className="relative h-32 overflow-hidden" style={{ background: breed.tone }}>
                <DogHead className="absolute right-4 -bottom-4 h-28 text-ink opacity-15" />
                {breed.indian && (
                  <span className="absolute top-3 left-3 rounded-full bg-surface px-3 py-0.5 text-sm font-semibold text-primary-ink">
                    {t('breeds.indianBadge')}
                  </span>
                )}
              </div>
              <div className="p-4">
                <h2 className="text-lg font-bold">{breed.name}</h2>
                <p className="text-muted">{breed.tagline}</p>
                <p className="mt-2 text-sm">
                  {t(`breeds.size.${breed.size}`)},{' '}
                  {t('breeds.energyShort', { level: t(`breeds.level.${breed.energy}`) })},{' '}
                  {t('breeds.heatShort', { level: t(`breeds.level.${breed.heat}`) })}
                </p>
              </div>
            </Link>
          </li>
        ))}
      </ul>
    </>
  )
}
