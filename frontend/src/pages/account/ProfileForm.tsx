import { useMutation } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { authFetch } from '../../auth/session'
import { useAuth, type User } from '../../auth/useAuth'
import { Button, ErrorMessage, Field } from '../../components/form'

export default function ProfileForm({ user }: { user: User }) {
  const { t } = useTranslation()
  const { reloadUser } = useAuth()
  const [displayName, setDisplayName] = useState(user.displayName)
  const save = useMutation({
    mutationFn: async () => {
      await authFetch('/api/v1/me', 'PUT', { displayName })
      await reloadUser()
    },
  })

  function submit(event: FormEvent) {
    event.preventDefault()
    save.mutate()
  }

  return (
    <form onSubmit={submit} className="max-w-sm space-y-3">
      <h2 className="text-xl font-semibold">{t('account.profile')}</h2>
      <p>{user.email}</p>
      <Field
        label={t('fields.displayName')}
        required
        maxLength={80}
        value={displayName}
        onChange={(e) => setDisplayName(e.target.value)}
      />
      <ErrorMessage error={save.error} />
      {save.isSuccess && <p role="status">{t('account.saved')}</p>}
      <Button busy={save.isPending}>{t('account.save')}</Button>
    </form>
  )
}
