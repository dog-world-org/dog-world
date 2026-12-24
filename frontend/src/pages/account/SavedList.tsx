import { X } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { ListStatus } from '../../components/ui'
import { savedLink, useSaved } from '../../data/saved'

/** My account: the pages this person saved, newest first, one tap to open or remove. */
export default function SavedList() {
  const { t } = useTranslation()
  const saved = useSaved()

  return (
    <section aria-labelledby="saved-heading" className="max-w-xl space-y-3">
      <h2 id="saved-heading" className="text-xl font-bold">
        {t('saved.heading')}
      </h2>
      <ListStatus query={saved.query} empty={t('saved.none')} />
      {saved.items.length > 0 && (
        <ul className="divide-y divide-hairline rounded-2xl bg-surface ring-1 ring-hairline">
          {saved.items.map((item) => {
            const title = item.title ?? item.slug
            return (
              <li key={`${item.type}/${item.slug}`} className="flex items-center gap-3 px-4 py-2">
                <Link to={savedLink(item)} className="min-h-11 flex-1 py-2 font-medium">
                  {title}
                  <span className="block text-sm font-normal text-muted">
                    {t(`saved.types.${item.type}`)}
                  </span>
                </Link>
                <button
                  type="button"
                  onClick={() => saved.remove(item)}
                  disabled={saved.change.isPending}
                  aria-label={t('saved.remove', { title })}
                  className="grid size-11 place-items-center rounded-xl text-muted hover:bg-primary-soft"
                >
                  <X aria-hidden size={20} />
                </button>
              </li>
            )
          })}
        </ul>
      )}
      {saved.change.isError && <p role="alert">{t('saved.failed')}</p>}
    </section>
  )
}
