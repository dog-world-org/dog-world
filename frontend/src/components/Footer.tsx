import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import Logo from './Logo'

const PAGES = ['about', 'contact', 'grievance', 'terms', 'privacy', 'disclaimer'] as const

export default function Footer() {
  const { t } = useTranslation()
  return (
    <footer className="no-print mt-16 border-t border-hairline bg-surface">
      <div className="mx-auto grid max-w-6xl gap-6 px-4 py-8 sm:grid-cols-[1fr_auto]">
        <div className="max-w-md space-y-2">
          <div className="flex items-center gap-2">
            <Logo size={28} />
            <span className="display text-lg text-primary">{t('header.title')}</span>
          </div>
          <p className="text-sm text-muted">{t('footer.mission')}</p>
          <p className="text-sm text-muted">{t('footer.noMoney')}</p>
        </div>
        <nav aria-label={t('footer.label')}>
          <ul className="grid grid-cols-2 gap-x-6 text-sm">
            {PAGES.map((page) => (
              <li key={page}>
                <Link
                  to={`/${page}`}
                  className="inline-flex min-h-11 items-center hover:text-primary"
                >
                  {t(`footer.${page}`)}
                </Link>
              </li>
            ))}
          </ul>
        </nav>
      </div>
    </footer>
  )
}
