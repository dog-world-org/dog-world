import { useMutation } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { signOut } from '../auth/session'
import { useAuth } from '../auth/useAuth'

export default function Header() {
  const { t } = useTranslation()
  const { user, loading } = useAuth()
  // A protected page sends you to the sign-in page by itself once you are signed out.
  const leave = useMutation({ mutationFn: signOut })

  return (
    <header className="border-b border-gray-200 p-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Link to="/" className="text-xl font-bold">
          {t('header.title')}
        </Link>
        <nav className="flex flex-wrap items-center gap-4">
          {user && (
            <>
              {user.role !== 'USER' && <Link to="/admin">{t('header.admin')}</Link>}
              <Link to="/account">{t('header.account')}</Link>
              <button type="button" onClick={() => leave.mutate()} className="underline">
                {t('header.signOut')}
              </button>
            </>
          )}
          {!user && !loading && <Link to="/signin">{t('header.signIn')}</Link>}
          <Link
            to="/emergency"
            className="rounded-lg bg-red-700 px-4 py-3 font-semibold text-white"
          >
            {t('header.emergency')}
          </Link>
        </nav>
      </div>
      {leave.isError && (
        <p role="alert" className="mt-2 text-red-800">
          {t('header.signOutFailed')}
        </p>
      )}
    </header>
  )
}
