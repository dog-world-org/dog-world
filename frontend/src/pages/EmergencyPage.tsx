import { useTranslation } from 'react-i18next'

export default function EmergencyPage() {
  const { t } = useTranslation()

  return (
    <>
      <h1 className="text-2xl font-bold">{t('emergency.heading')}</h1>
      <p className="mt-2">{t('emergency.placeholder')}</p>
    </>
  )
}
