import { HeartPulse, House, IdCard, LayoutGrid, Stethoscope, X } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, NavLink, useLocation } from 'react-router'
import { useAuth } from '../auth/useAuth'
import MenuPanel from './MenuPanel'

const TABS = [
  { to: '/', icon: House, key: 'nav.home' },
  { to: '/first-aid', icon: HeartPulse, key: 'nav.firstAid.short' },
  { to: '/directory', icon: Stethoscope, key: 'nav.directory.short' },
  { to: '/account/dogs', icon: IdCard, key: 'nav.healthCard.label' },
]

const TAB = 'flex min-h-14 flex-1 flex-col items-center justify-center gap-0.5 text-xs font-medium'

/** The bar at the bottom of a phone screen, in reach of a thumb. "More" opens every section. */
export default function BottomBar() {
  const { t } = useTranslation()
  const { user } = useAuth()
  const location = useLocation()

  // The menu belongs to the page it was opened on, so it closes by itself when the page changes.
  const [openOn, setOpenOn] = useState<string | null>(null)
  const open = openOn === location.pathname
  const setOpen = (value: boolean) => setOpenOn(value ? location.pathname : null)

  return (
    <>
      {open && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label={t('nav.more')}
          className="fixed inset-x-0 top-0 bottom-0 z-40 overflow-y-auto bg-page px-4 pt-4 pb-bar sm:hidden"
        >
          <div className="mb-4 flex items-center justify-between">
            <h2 className="display text-2xl">{t('nav.everything')}</h2>
            <button
              type="button"
              onClick={() => setOpen(false)}
              className="grid size-11 place-items-center rounded-lg"
              aria-label={t('common.close')}
            >
              <X aria-hidden />
            </button>
          </div>
          <MenuPanel onPick={() => setOpen(false)} />
          <div className="mt-6 flex flex-wrap gap-2 border-t border-hairline pt-4">
            {user ? (
              <>
                <Link
                  to="/account"
                  className="min-h-11 rounded-xl bg-primary-soft px-4 py-2.5 font-semibold text-primary-ink"
                >
                  {t('header.account')}
                </Link>
                {user.role !== 'USER' && (
                  <Link
                    to="/admin"
                    className="min-h-11 rounded-xl bg-primary-soft px-4 py-2.5 font-semibold text-primary-ink"
                  >
                    {t('header.admin')}
                  </Link>
                )}
              </>
            ) : (
              <Link
                to="/signin"
                className="min-h-11 rounded-xl bg-primary px-4 py-2.5 font-semibold text-on-primary"
              >
                {t('header.signIn')}
              </Link>
            )}
          </div>
        </div>
      )}

      <nav
        aria-label={t('nav.bottom')}
        className="no-print fixed inset-x-0 bottom-0 z-50 flex border-t border-hairline bg-surface pb-[env(safe-area-inset-bottom)] sm:hidden"
      >
        {TABS.map((tab) => (
          <NavLink
            key={tab.to}
            to={tab.to}
            end={tab.to === '/'}
            className={({ isActive }) =>
              `${TAB} ${isActive && !open ? 'text-primary' : 'text-muted'}`
            }
          >
            <tab.icon aria-hidden size={22} />
            {t(tab.key)}
          </NavLink>
        ))}
        <button
          type="button"
          aria-expanded={open}
          onClick={() => setOpen(!open)}
          className={`${TAB} ${open ? 'text-primary' : 'text-muted'}`}
        >
          <LayoutGrid aria-hidden size={22} />
          {t('nav.more')}
        </button>
      </nav>
    </>
  )
}
