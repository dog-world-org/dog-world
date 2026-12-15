import { useMutation } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useLocation } from 'react-router'
import { publicPost } from '../api'
import { Button, ErrorMessage, Field, PasswordField } from '../components/form'
import { linkToken } from '../linkToken'
import { passwordStrength } from '../passwordStrength'

/** Asks for a reset link, or, when opened from that link, sets the new password. */
export default function ResetPage() {
  const token = linkToken(useLocation().hash)
  return token ? <NewPassword token={token} /> : <RequestLink />
}

function RequestLink() {
  const { t } = useTranslation()
  const [email, setEmail] = useState('')
  const request = useMutation({
    mutationFn: () => publicPost('/api/v1/auth/reset-request', { email }),
  })

  function submit(event: FormEvent) {
    event.preventDefault()
    request.mutate()
  }

  return (
    <form onSubmit={submit} className="mx-auto max-w-sm space-y-4">
      <h1 className="text-2xl font-bold">{t('reset.heading')}</h1>
      <Field
        label={t('fields.email')}
        type="email"
        autoComplete="email"
        required
        value={email}
        onChange={(e) => setEmail(e.target.value)}
      />
      <ErrorMessage error={request.error} />
      {request.isSuccess && <p role="status">{t('reset.sent')}</p>}
      <Button busy={request.isPending}>{t('reset.send')}</Button>
    </form>
  )
}

function NewPassword({ token }: { token: string }) {
  const { t } = useTranslation()
  const [password, setPassword] = useState('')
  const reset = useMutation({
    mutationFn: () => publicPost('/api/v1/auth/reset', { token, password }),
  })

  function submit(event: FormEvent) {
    event.preventDefault()
    reset.mutate()
  }

  if (reset.isSuccess) {
    return (
      <div className="mx-auto max-w-sm space-y-4">
        <p role="status">{t('reset.done')}</p>
        <Link to="/signin" className="underline">
          {t('signIn.heading')}
        </Link>
      </div>
    )
  }

  return (
    <form onSubmit={submit} className="mx-auto max-w-sm space-y-4">
      <h1 className="text-2xl font-bold">{t('reset.newHeading')}</h1>
      <PasswordField
        label={t('fields.newPassword')}
        autoComplete="new-password"
        required
        minLength={10}
        maxLength={128}
        hint={t(`strength.${passwordStrength(password)}`)}
        value={password}
        onChange={(e) => setPassword(e.target.value)}
      />
      <ErrorMessage error={reset.error} />
      <Button busy={reset.isPending}>{t('reset.save')}</Button>
    </form>
  )
}
