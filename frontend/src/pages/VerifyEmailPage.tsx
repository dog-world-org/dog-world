import { useMutation } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link, useLocation } from 'react-router'
import { publicPost } from '../api'
import { useAuth } from '../auth/useAuth'
import { ErrorMessage } from '../components/form'
import { linkToken } from '../linkToken'

/** A button, not automatic: some email scanners open links, which would use them up. */
export default function VerifyEmailPage() {
  const { t } = useTranslation()
  const token = linkToken(useLocation().hash)
  const { user, loading, reloadUser } = useAuth()
  const verify = useMutation({
    mutationFn: async () => {
      await publicPost('/api/v1/auth/verify-email', { token })
      if (user) await reloadUser()
    },
  })

  return (
    <div className="mx-auto max-w-sm space-y-4">
      <h1 className="text-2xl font-bold">{t('verify.heading')}</h1>
      {verify.isSuccess ? (
        <p role="status">{t('verify.done')}</p>
      ) : (
        <button
          type="button"
          // Wait until we know who is signed in, so their page can be brought up to date.
          disabled={!token || loading || verify.isPending}
          onClick={() => verify.mutate()}
          className="rounded-lg bg-primary px-4 py-3 font-semibold text-on-primary disabled:opacity-60"
        >
          {t('verify.submit')}
        </button>
      )}
      <ErrorMessage error={verify.error} />
      <Link to="/account" className="block underline">
        {t('header.account')}
      </Link>
    </div>
  )
}
