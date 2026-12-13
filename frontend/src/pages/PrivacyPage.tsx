import { useTranslation } from 'react-i18next'

export default function PrivacyPage() {
  const { t } = useTranslation()

  return (
    <div className="space-y-3">
      <h1 className="text-2xl font-bold">{t('privacy.heading')}</h1>
      <p className="rounded-lg bg-warn-soft text-warn-ink p-3">{t('privacy.draft')}</p>
      <p>{t('privacy.stored')}</p>
      <p>{t('privacy.use')}</p>
      <p>{t('privacy.rights')}</p>
    </div>
  )
}
