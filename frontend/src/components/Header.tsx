import { useMutation } from '@tanstack/react-query'
import { ChevronDown, Search, Siren } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, NavLink, useLocation } from 'react-router'
import { signOut } from '../auth/session'
import { useAuth } from '../auth/useAuth'
import Logo from './Logo'
import MenuPanel from './MenuPanel'
import SearchBox from './SearchBox'

// Big enough to tap with a thumb.
const LINK = 'flex min-h-11 items-center rounded-lg px-3 font-medium hover:bg-primary-soft'
const NAV = ({ isActive }: { isActive: boolean }) =>
  `${LINK} ${isActive ? 'text-primary' : 'text-ink'}`

/**
 * On a phone: logo, search and the Emergency button; everything else is in the bottom bar.
 * On a wide screen: the main sections, an "Explore" menu with all of them, search and the account.
 */
export default function Header() {
  const { t } = useTranslation()
  const { user, loading } = useAuth()
  const location = useLocation()
  // A protected page sends you to the sign-in page by itself once you are signed out.
  const leave = useMutation({ mutationFn: signOut })

  // The menu belongs to the page it was opened on, so it closes by itself when the page changes.
  const [openOn, setOpenOn] = useState<string | null>(null)
  const menuOpen = openOn === location.pathname
  const setMenuOpen = (value: boolean) => setOpenOn(value ? location.pathname : null)

  return (
    <header className="no-print sticky top-0 z-30 border-b border-hairline bg-page/95 backdrop-blur">
      <div className="mx-auto flex max-w-6xl items-center gap-2 px-4 py-2">
        <Link to="/" className="flex min-h-11 items-center gap-2 pr-2">
          <Logo />
          <span className="display text-xl text-primary">{t('header.title')}</span>
        </Link>

        <nav aria-label={t('header.main')} className="hidden items-center lg:flex">
          <button
            type="button"
            className={LINK}
            aria-expanded={menuOpen}
            onClick={() => setMenuOpen(!menuOpen)}
          >
            {t('header.explore')}
            <ChevronDown aria-hidden size={18} className={menuOpen ? 'rotate-180' : ''} />
          </button>
          <NavLink to="/first-aid" className={NAV}>
            {t('nav.firstAid.label')}
          </NavLink>
          <NavLink to="/directory" className={NAV}>
            {t('nav.directory.label')}
          </NavLink>
          <NavLink to="/account/dogs" className={NAV}>
            {t('nav.healthCard.label')}
          </NavLink>
        </nav>

        <div className="ml-auto hidden max-w-xs flex-1 md:block">
          <SearchBox compact />
        </div>

        <Link
          to="/search"
          className="ml-auto grid size-11 place-items-center rounded-lg md:hidden"
          aria-label={t('search.open')}
        >
          <Search aria-hidden size={22} />
        </Link>

        <div className="hidden items-center sm:flex">
          {user && (
            <>
              {user.role !== 'USER' && (
                <Link to="/admin" className={LINK}>
                  {t('header.admin')}
                </Link>
              )}
              <Link to="/account" className={LINK}>
                {t('header.account')}
              </Link>
              <button type="button" onClick={() => leave.mutate()} className={LINK}>
                {t('header.signOut')}
              </button>
            </>
          )}
          {!user && !loading && (
            <Link to="/signin" className={LINK}>
              {t('header.signIn')}
            </Link>
          )}
        </div>

        <Link
          to="/emergency"
          className="inline-flex min-h-11 items-center gap-2 rounded-xl bg-danger px-3 font-semibold text-on-danger sm:px-4"
        >
          <Siren aria-hidden size={20} />
          {t('header.emergency')}
        </Link>
      </div>

      {menuOpen && (
        <div className="hidden border-t border-hairline bg-surface lg:block">
          <div className="mx-auto max-w-6xl px-4 py-6">
            <MenuPanel onPick={() => setMenuOpen(false)} />
          </div>
        </div>
      )}

      {leave.isError && (
        <p role="alert" className="mx-auto max-w-6xl px-4 pb-2 text-danger-ink">
          {t('header.signOutFailed')}
        </p>
      )}
    </header>
  )
}
