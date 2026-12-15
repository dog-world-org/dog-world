import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { fetchPing } from '../api'

export default function HomePage() {
  const { t } = useTranslation()
  const ping = useQuery({ queryKey: ['ping'], queryFn: fetchPing })

  let server = t('home.server.checking')
  if (ping.isSuccess) server = t('home.server.ok')
  if (ping.isError) server = t('home.server.down')

  return (
    <>
      <h1 className="text-2xl font-bold">{t('home.heading')}</h1>
      <p className="mt-2">{t('home.intro')}</p>
      <p className="mt-4">
        <Link to="/faq" className="inline-block py-3 underline">
          {t('home.faq')}
        </Link>
      </p>
      <p role="status" className="mt-6 text-sm text-muted">
        {server}
      </p>
    </>
  )
}
