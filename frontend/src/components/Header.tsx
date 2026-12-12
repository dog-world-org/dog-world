import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'

export default function Header() {
  const { t } = useTranslation()

  return (
    <header className="flex items-center justify-between border-b border-gray-200 p-4">
      <Link to="/" className="text-xl font-bold">
        {t('header.title')}
      </Link>
      <Link to="/emergency" className="rounded-lg bg-red-700 px-4 py-3 font-semibold text-white">
        {t('header.emergency')}
      </Link>
    </header>
  )
}
