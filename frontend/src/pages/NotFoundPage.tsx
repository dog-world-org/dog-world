import { Home, Search, Siren } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'

/**
 * Shown for any address the site does not know, and for a guide, breed, place or dog that does not
 * exist. Emergency help is always the first way out.
 */
export default function NotFoundPage() {
  const { t } = useTranslation()
  return (
    <section aria-labelledby="not-found" className="mx-auto max-w-xl py-8 text-center">
      <p className="display text-7xl text-primary" aria-hidden>
        404
      </p>
      <h1 id="not-found" className="display mt-2 text-3xl">
        {t('notFound.heading')}
      </h1>
      <p className="mt-3 text-lg text-muted">{t('notFound.text')}</p>
      <div className="mt-6 flex flex-col gap-3 sm:flex-row sm:justify-center">
        <Link
          to="/emergency"
          className="inline-flex min-h-12 items-center justify-center gap-2 rounded-xl bg-danger px-5 font-semibold text-on-danger"
        >
          <Siren aria-hidden size={20} /> {t('notFound.emergency')}
        </Link>
        <Link
          to="/"
          className="inline-flex min-h-12 items-center justify-center gap-2 rounded-xl bg-primary px-5 font-semibold text-on-primary"
        >
          <Home aria-hidden size={20} /> {t('notFound.home')}
        </Link>
        <Link
          to="/search"
          className="inline-flex min-h-12 items-center justify-center gap-2 rounded-xl px-5 font-semibold text-primary ring-1 ring-line"
        >
          <Search aria-hidden size={20} /> {t('notFound.search')}
        </Link>
      </div>
    </section>
  )
}
