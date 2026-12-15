import { useMutation } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { signOut } from '../auth/session'
import { useAuth } from '../auth/useAuth'

// Big enough to tap with a thumb.
const LINK = 'flex min-h-11 items-center'

export default function Header() {
  const { t } = useTranslation()
  const { user, loading } = useAuth()
  // A protected page sends you to the sign-in page by itself once you are signed out.
  const leave = useMutation({ mutationFn: signOut })

  return (
    <header className="border-b border-line p-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Link to="/" className="flex min-h-11 items-center text-xl font-bold text-primary">
          {t('header.title')}
        </Link>
        <nav className="flex flex-wrap items-center gap-4">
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
              <button type="button" onClick={() => leave.mutate()} className={`${LINK} underline`}>
                {t('header.signOut')}
              </button>
            </>
          )}
          {!user && !loading && (
            <Link to="/signin" className={LINK}>
              {t('header.signIn')}
            </Link>
          )}
          <Link to="/legal-help" className={LINK}>
            {t('header.legal')}
          </Link>
          <Link to="/home-vet" className={LINK}>
            {t('header.homeVet')}
          </Link>
          <Link to="/grooming" className={LINK}>
            {t('header.grooming')}
          </Link>
          <Link
            to="/emergency"
            className="rounded-lg bg-danger px-4 py-3 font-semibold text-on-danger"
          >
            {t('header.emergency')}
          </Link>
        </nav>
      </div>
      {leave.isError && (
        <p role="alert" className="mt-2 text-danger-ink">
          {t('header.signOutFailed')}
        </p>
      )}
    </header>
  )
}
