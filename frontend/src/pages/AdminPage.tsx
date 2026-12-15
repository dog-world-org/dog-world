import { useTranslation } from 'react-i18next'

export default function AdminPage() {
  const { t } = useTranslation()

  return (
    <>
      <h1 className="text-2xl font-bold">{t('admin.heading')}</h1>
      <p className="mt-2">{t('admin.placeholder')}</p>
    </>
  )
}
