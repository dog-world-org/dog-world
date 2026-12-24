import { Bookmark, BookmarkCheck } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useLocation } from 'react-router'
import { useSaved, type SavedItem } from '../data/saved'

/**
 * "Save" on a guide, food, breed or place, so it is one tap away in My account. Signed out, a tap
 * asks the person to sign in and brings them back here.
 */
export default function SaveButton({ item }: { item: SavedItem }) {
  const { t } = useTranslation()
  const location = useLocation()
  const saved = useSaved()
  const [askSignIn, setAskSignIn] = useState(false)
  const on = saved.has(item)

  function press() {
    if (!saved.signedIn) setAskSignIn(true)
    else saved.toggle(item)
  }

  const Icon = on ? BookmarkCheck : Bookmark
  return (
    <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
      <button
        type="button"
        aria-pressed={on}
        onClick={press}
        disabled={saved.change.isPending || (saved.signedIn && saved.query.isPending)}
        className={`inline-flex min-h-11 items-center gap-1.5 rounded-xl px-3 font-semibold ring-1 ${
          on ? 'bg-primary-soft text-primary-ink ring-primary' : 'bg-surface text-primary ring-line'
        }`}
      >
        <Icon aria-hidden size={20} />
        {on ? t('saved.saved') : t('saved.save')}
      </button>
      {askSignIn && (
        <p role="status">
          {t('saved.signInFirst')}{' '}
          <Link
            to="/signin"
            state={{ from: location.pathname + location.search }}
            className="font-semibold underline"
          >
            {t('report.signIn')}
          </Link>
        </p>
      )}
      {saved.change.isError && <p role="alert">{t('saved.failed')}</p>}
    </div>
  )
}
