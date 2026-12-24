import { useMutation } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router'
import { accountDeleted, authFetch } from '../../auth/session'
import { Button, ErrorMessage, PasswordField } from '../../components/form'

/** Download everything we keep about you, or delete your account (DPDP Act rights). */
export default function MyData({ isOwner }: { isOwner: boolean }) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [password, setPassword] = useState('')
  const [deleting, setDeleting] = useState(false)

  const download = useMutation({
    mutationFn: () => authFetch<unknown>('/api/v1/me/export'),
    onSuccess: (data) => {
      const file = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' })
      const link = document.createElement('a')
      link.href = URL.createObjectURL(file)
      link.download = 'dog-world-my-data.json'
      link.click()
      URL.revokeObjectURL(link.href)
    },
  })
  const remove = useMutation({
    mutationFn: () => authFetch('/api/v1/me/delete', 'POST', { password }),
    onSuccess: () => {
      accountDeleted()
      void navigate('/', { replace: true })
    },
  })

  function submit(event: FormEvent) {
    event.preventDefault()
    remove.mutate()
  }

  return (
    <section className="max-w-sm space-y-3">
      <h2 className="text-xl font-semibold">{t('account.myData')}</h2>
      <p className="text-muted">{t('account.myDataText')}</p>
      <button
        type="button"
        onClick={() => download.mutate()}
        disabled={download.isPending}
        className="min-h-11 rounded-xl px-4 font-semibold ring-1 ring-line"
      >
        {t('account.download')}
      </button>
      <ErrorMessage error={download.error} />
      {isOwner ? (
        <p className="text-sm text-muted">{t('account.ownerCannotDelete')}</p>
      ) : !deleting ? (
        <button
          type="button"
          onClick={() => setDeleting(true)}
          className="block min-h-11 font-semibold text-danger-ink underline"
        >
          {t('account.deleteAccount')}
        </button>
      ) : (
        <form onSubmit={submit} className="space-y-3 rounded-2xl bg-danger-soft p-4">
          <p className="font-semibold text-danger-ink">{t('account.deleteWarning')}</p>
          <PasswordField
            label={t('fields.currentPassword')}
            autoComplete="current-password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
          <ErrorMessage error={remove.error} />
          <Button busy={remove.isPending}>{t('account.deleteForever')}</Button>
        </form>
      )}
    </section>
  )
}
