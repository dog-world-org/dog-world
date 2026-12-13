import type { ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { Navigate, useLocation } from 'react-router'
import { useAuth, type User } from './useAuth'

type Props = { roles?: User['role'][]; children: ReactNode }

/** Hides a page from people who are signed out. The server checks access itself on every call. */
export default function RequireAuth({ roles, children }: Props) {
  const { user, loading } = useAuth()
  const location = useLocation()
  const { t } = useTranslation()

  if (loading) return <p role="status">{t('common.loading')}</p>
  if (!user) return <Navigate to="/signin" replace state={{ from: location.pathname }} />
  if (roles && !roles.includes(user.role)) return <Navigate to="/" replace />
  return children
}
