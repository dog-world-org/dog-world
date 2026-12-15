import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { authFetch } from '../../auth/session'
import { Button, ErrorMessage, PasswordField } from '../../components/form'
import { passwordStrength } from '../../passwordStrength'

export default function PasswordForm() {
  const { t } = useTranslation()
  const queryClient = useQueryClient()
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const change = useMutation({
    mutationFn: () => authFetch('/api/v1/me/password', 'POST', { currentPassword, newPassword }),
    onSuccess: () => {
      setCurrentPassword('')
      setNewPassword('')
      // The other devices were signed out.
      void queryClient.invalidateQueries({ queryKey: ['sessions'] })
    },
  })

  function submit(event: FormEvent) {
    event.preventDefault()
    change.mutate()
  }

  return (
    <form onSubmit={submit} className="max-w-sm space-y-3">
      <h2 className="text-xl font-semibold">{t('account.changePassword')}</h2>
      <PasswordField
        label={t('fields.currentPassword')}
        autoComplete="current-password"
        required
        value={currentPassword}
        onChange={(e) => setCurrentPassword(e.target.value)}
      />
      <PasswordField
        label={t('fields.newPassword')}
        autoComplete="new-password"
        required
        minLength={10}
        maxLength={128}
        hint={t(`strength.${passwordStrength(newPassword)}`)}
        value={newPassword}
        onChange={(e) => setNewPassword(e.target.value)}
      />
      <ErrorMessage error={change.error} />
      {change.isSuccess && <p role="status">{t('account.passwordChanged')}</p>}
      <Button busy={change.isPending}>{t('account.changePassword')}</Button>
    </form>
  )
}
