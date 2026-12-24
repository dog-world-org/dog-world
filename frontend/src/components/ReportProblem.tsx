import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useLocation } from 'react-router'
import { authFetch } from '../auth/session'
import { useAuth } from '../auth/useAuth'
import { ErrorMessage } from './form'

export type ReportTarget = 'PLACE' | 'ARTICLE' | 'FOOD' | 'BREED' | 'SHOP_LINK' | 'OTHER'

/**
 * "Something wrong here?" under a listing or guide. One tap opens a short box; the note goes to the
 * admin queue (POST /api/v1/me/suggestions). Needs a signed-in account with a confirmed email, so
 * the queue is not flooded by bots.
 */
export default function ReportProblem({ target, label }: { target: ReportTarget; label: string }) {
  const { t } = useTranslation()
  const { user } = useAuth()
  const location = useLocation()
  const [open, setOpen] = useState(false)
  const [message, setMessage] = useState('')
  const send = useMutation({
    mutationFn: () =>
      authFetch('/api/v1/me/suggestions', 'POST', {
        targetType: target,
        targetLabel: label.slice(0, 200),
        message: message.trim(),
      }),
  })

  if (send.isSuccess) return <p role="status">{t('report.thanks')}</p>
  if (!open)
    return (
      <button
        type="button"
        onClick={() => setOpen(true)}
        className="min-h-11 font-semibold text-primary underline"
      >
        {t('report.open')}
      </button>
    )
  if (!user)
    return (
      <p>
        {t('report.signInFirst')}{' '}
        <Link to="/signin" state={{ from: location.pathname }} className="font-semibold underline">
          {t('report.signIn')}
        </Link>
      </p>
    )
  return (
    <form
      onSubmit={(event) => {
        event.preventDefault()
        send.mutate()
      }}
      className="space-y-2"
    >
      <label htmlFor="report" className="block font-semibold text-ink">
        {t('report.label')}
      </label>
      <textarea
        id="report"
        value={message}
        minLength={5}
        maxLength={2000}
        required
        onChange={(event) => setMessage(event.target.value)}
        placeholder={t('report.placeholder')}
        className="min-h-24 w-full rounded-xl border border-line bg-surface p-3 text-ink"
      />
      <ErrorMessage error={send.error} />
      <button
        type="submit"
        disabled={send.isPending}
        className="min-h-11 rounded-xl bg-primary px-4 font-semibold text-on-primary"
      >
        {t('report.send')}
      </button>
    </form>
  )
}
