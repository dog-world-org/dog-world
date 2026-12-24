import { WifiOff } from 'lucide-react'
import { useSyncExternalStore } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'

function watch(changed: () => void) {
  window.addEventListener('online', changed)
  window.addEventListener('offline', changed)
  return () => {
    window.removeEventListener('online', changed)
    window.removeEventListener('offline', changed)
  }
}

/** With no signal, says what still works: Emergency contacts and first aid kept on this phone. */
export default function OfflineNotice() {
  const { t } = useTranslation()
  const online = useSyncExternalStore(watch, () => navigator.onLine)
  if (online) return null
  return (
    <div role="status" className="bg-warn-soft px-4 py-2 text-warn-ink">
      <p className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-2">
        <WifiOff aria-hidden size={18} />
        <span className="font-semibold">{t('offline.title')}</span>
        <span>{t('offline.stillWorks')}</span>
        <Link to="/emergency" className="font-semibold underline">
          {t('offline.emergency')}
        </Link>
        <Link to="/first-aid" className="font-semibold underline">
          {t('offline.firstAid')}
        </Link>
      </p>
    </div>
  )
}
