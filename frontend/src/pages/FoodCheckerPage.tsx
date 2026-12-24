import { useQuery } from '@tanstack/react-query'
import { Salad } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useSearchParams } from 'react-router'
import { Chip, ListStatus, PageHeader } from '../components/ui'
import { findFoods, loadFoods, type Food, type Verdict } from '../data/foods'
import VerdictBadge from './food/Verdict'
import SaveButton from '../components/SaveButton'

const VERDICTS: Verdict[] = ['TOXIC', 'CAUTION', 'SAFE']

/** "Is it safe?": type a food, see the verdict at once. Below, everything A to Z. */
export default function FoodCheckerPage() {
  const { t } = useTranslation()
  // ?q= opens a food straight away, for example from the Saved list.
  const [search] = useSearchParams()
  const [words, setWords] = useState(search.get('q') ?? '')
  const [only, setOnly] = useState<Verdict | null>(null)
  const foods = useQuery({ queryKey: ['foods'], queryFn: loadFoods })
  const all = foods.data ?? []
  const found = findFoods(all, words)
  const list = [...all]
    .filter((food) => !only || food.verdict === only)
    .sort((a, b) => a.name.localeCompare(b.name))

  return (
    <>
      <PageHeader icon={Salad} title={t('food.heading')} intro={t('food.intro')} />

      <label htmlFor="food" className="mb-1 block font-semibold">
        {t('food.searchLabel')}
      </label>
      <input
        id="food"
        type="search"
        value={words}
        onChange={(event) => setWords(event.target.value)}
        placeholder={t('food.placeholder')}
        className="min-h-14 w-full rounded-xl border border-line bg-surface px-4 text-lg"
      />
      <div aria-live="polite" className="mt-4 space-y-3">
        {found.map((food) => (
          <Answer key={food.slug} food={food} />
        ))}
        {words.trim() && foods.data && found.length === 0 && (
          <p className="rounded-2xl bg-surface p-5 ring-1 ring-hairline">
            {t('food.notListedLong')}
          </p>
        )}
      </div>

      <section aria-labelledby="az" className="mt-10">
        <h2 id="az" className="mb-3 text-xl font-bold">
          {t('food.all')}
        </h2>
        {/* Loading shows here, below the box, so nothing above it moves when the list arrives. */}
        <ListStatus query={foods} />
        <div className="-mx-4 mb-4 flex gap-2 overflow-x-auto px-4">
          {VERDICTS.map((verdict) => (
            <Chip
              key={verdict}
              on={only === verdict}
              onClick={() => setOnly(only === verdict ? null : verdict)}
            >
              {t(`food.verdict.${verdict}`)}
            </Chip>
          ))}
        </div>
        <ul className="divide-y divide-hairline rounded-2xl bg-surface ring-1 ring-hairline">
          {list.map((food) => (
            <li key={food.slug} className="flex items-center justify-between gap-3 px-4 py-3">
              <button
                type="button"
                className="min-h-11 text-left font-medium"
                onClick={() => setWords(food.name)}
              >
                {food.name}
              </button>
              <VerdictBadge verdict={food.verdict} />
            </li>
          ))}
        </ul>
      </section>
    </>
  )
}

function Answer({ food }: { food: Food }) {
  const { t } = useTranslation()
  return (
    <article className="rounded-2xl bg-surface p-5 ring-1 ring-hairline">
      <div className="mb-2 flex flex-wrap items-center justify-between gap-2">
        <h2 className="text-2xl font-bold">{food.name}</h2>
        <VerdictBadge verdict={food.verdict} large />
      </div>
      {food.aliases.length > 0 && (
        <p className="text-sm text-muted">
          {t('food.alsoCalled', { names: food.aliases.join(', ') })}
        </p>
      )}
      <p className="mt-2 text-lg">{food.why}</p>
      <div className="mt-3">
        <SaveButton item={{ type: 'FOOD', slug: food.slug, title: food.name }} />
      </div>
      {food.symptoms && (
        <p className="mt-2">
          <span className="font-semibold">{t('food.symptoms')}</span> {food.symptoms}
        </p>
      )}
      {food.guide && (
        <Link
          to={`/first-aid/${food.guide}`}
          className="mt-3 inline-flex min-h-12 items-center rounded-xl bg-danger px-4 font-semibold text-on-danger"
        >
          {t('food.ateIt')}
        </Link>
      )}
    </article>
  )
}
