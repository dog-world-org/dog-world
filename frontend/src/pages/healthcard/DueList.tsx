import { Bug, Pill, Syringe } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import type { Due } from '../../data/dogs'

const ICON = { vaccine: Syringe, deworming: Pill, tickFlea: Bug }

/** Vaccines and treatments that are due, with how soon in words, not only colour. */
export default function DueList({ items, showDog = true }: { items: Due[]; showDog?: boolean }) {
  const { t } = useTranslation()
  return (
    <ul className="divide-y divide-hairline">
      {items.map((item) => {
        const Icon = ICON[item.kind]
        const overdue = item.inDays < 0
        return (
          <li
            key={`${item.dogId}-${item.kind}-${item.what}`}
            className="flex items-center gap-3 py-3"
          >
            <span
              className={`grid size-10 shrink-0 place-items-center rounded-full ${
                overdue ? 'bg-danger-soft text-danger-ink' : 'bg-warn-soft text-warn-ink'
              }`}
            >
              <Icon aria-hidden size={20} />
            </span>
            <div className="min-w-0 flex-1">
              <p className="font-semibold">
                {showDog ? (
                  <Link to={`/account/dogs/${item.dogId}`} className="hover:underline">
                    {t('healthCard.dueFor', {
                      dog: item.dogName,
                      what: t(`healthCard.kinds.${item.kind}`),
                    })}
                  </Link>
                ) : (
                  t(`healthCard.kinds.${item.kind}`)
                )}
              </p>
              <p className="truncate text-sm text-muted">{item.what}</p>
            </div>
            <span
              className={`shrink-0 text-sm font-semibold ${overdue ? 'text-danger-ink' : 'text-warn-ink'}`}
            >
              {overdue
                ? t('healthCard.overdue', { count: -item.inDays })
                : item.inDays === 0
                  ? t('healthCard.today')
                  : t('healthCard.inDays', { count: item.inDays })}
            </span>
          </li>
        )
      })}
    </ul>
  )
}
