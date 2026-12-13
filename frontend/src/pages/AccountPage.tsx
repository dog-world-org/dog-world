import { useTranslation } from 'react-i18next'
import { useAuth } from '../auth/useAuth'
import Devices from './account/Devices'
import PasswordForm from './account/PasswordForm'
import ProfileForm from './account/ProfileForm'
import VerifyBanner from './account/VerifyBanner'

export default function AccountPage() {
  const { t } = useTranslation()
  const { user } = useAuth()
  if (!user) return null

  return (
    <div className="space-y-8">
      <h1 className="text-2xl font-bold">{t('account.heading')}</h1>
      {!user.emailVerified && <VerifyBanner />}
      <ProfileForm user={user} />
      <PasswordForm />
      <Devices />
    </div>
  )
}
