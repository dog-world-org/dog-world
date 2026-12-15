import { useMutation } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { authFetch } from '../../auth/session'
import { ErrorMessage } from '../../components/form'

export default function VerifyBanner() {
  const { t } = useTranslation()
  const resend = useMutation({
    mutationFn: () => authFetch('/api/v1/me/resend-verification', 'POST'),
  })

  return (
    <div className="space-y-2 rounded-lg border border-warn-ink bg-warn-soft text-warn-ink p-4">
      <p>{t('account.unverified')}</p>
      {resend.isSuccess ? (
        <p role="status">{t('account.resent')}</p>
      ) : (
        <button type="button" className="underline" onClick={() => resend.mutate()}>
          {t('account.resend')}
        </button>
      )}
      <ErrorMessage error={resend.error} />
    </div>
  )
}
