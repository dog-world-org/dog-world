import { useQuery } from '@tanstack/react-query'
import { Salad } from 'lucide-react'
import { useId, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { findFoods, loadFoods } from '../../data/foods'
import VerdictBadge from './Verdict'

/** The food checker in a small box on the home page: answers as you type. */
export default function QuickFoodCheck() {
  const { t } = useTranslation()
  const id = useId()
  const [words, setWords] = useState('')
  const foods = useQuery({ queryKey: ['foods'], queryFn: loadFoods })
  const found = foods.data ? findFoods(foods.data, words).slice(0, 3) : []

  return (
    <section
      aria-labelledby={`${id}-h`}
      className="rounded-2xl border border-hairline bg-surface p-5"
    >
      <div className="mb-3 flex items-center gap-3">
        <Salad aria-hidden className="text-primary" />
        <h2 id={`${id}-h`} className="text-xl font-bold">
          {t('food.quick')}
        </h2>
      </div>
      <label htmlFor={id} className="sr-only">
        {t('food.searchLabel')}
      </label>
      <input
        id={id}
        type="search"
        value={words}
        onChange={(event) => setWords(event.target.value)}
        placeholder={t('food.placeholder')}
        className="min-h-12 w-full rounded-xl border border-line bg-surface px-4"
      />
      <ul aria-live="polite" className="mt-3 space-y-2">
        {found.map((food) => (
          <li key={food.slug} className="flex items-start justify-between gap-3">
            <div>
              <p className="font-semibold">{food.name}</p>
              <p className="text-sm text-muted">{food.why}</p>
            </div>
            <VerdictBadge verdict={food.verdict} />
          </li>
        ))}
        {words.trim() && foods.data && found.length === 0 && (
          <li className="text-muted">{t('food.notListed')}</li>
        )}
      </ul>
      <Link
        to="/is-it-safe"
        className="mt-3 inline-flex min-h-11 items-center font-semibold text-primary"
      >
        {t('food.seeAll')}
      </Link>
    </section>
  )
}
