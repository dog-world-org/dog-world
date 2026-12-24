import { useTranslation } from 'react-i18next'
import { useAuth } from '../auth/useAuth'
import Devices from './account/Devices'
import MyData from './account/MyData'
import SavedList from './account/SavedList'
import PasswordForm from './account/PasswordForm'
import ProfileForm from './account/ProfileForm'
import VerifyBanner from './account/VerifyBanner'

export default function AccountPage() {
  const { t } = useTranslation()
  const { user } = useAuth()
  if (!user) return null

  return (
    // Start afresh for another person, so no box keeps what the last one had in it.
    <div key={user.id} className="space-y-8">
      <h1 className="display text-4xl">{t('account.heading')}</h1>
      {!user.emailVerified && <VerifyBanner />}
      <SavedList />
      <ProfileForm user={user} />
      <PasswordForm />
      <Devices />
      <MyData isOwner={user.role === 'OWNER'} />
    </div>
  )
}
