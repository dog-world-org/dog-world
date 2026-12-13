import { useMutation } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, Navigate, useLocation } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { Button, Checkbox, ErrorMessage, Field, PasswordField } from '../components/form'

export default function SignInPage() {
  const { t } = useTranslation()
  const { user, signIn } = useAuth()
  const location = useLocation()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [rememberMe, setRememberMe] = useState(false)
  const attempt = useMutation({ mutationFn: () => signIn(email, password, rememberMe) })

  // Go back to the page that asked for the sign-in.
  if (user) return <Navigate to={location.state?.from ?? '/account'} replace />

  function submit(event: FormEvent) {
    event.preventDefault()
    attempt.mutate()
  }

  return (
    <form onSubmit={submit} className="mx-auto max-w-sm space-y-4">
      <h1 className="text-2xl font-bold">{t('signIn.heading')}</h1>
      <Field
        label={t('fields.email')}
        type="email"
        autoComplete="email"
        required
        value={email}
        onChange={(e) => setEmail(e.target.value)}
      />
      <PasswordField
        label={t('fields.password')}
        autoComplete="current-password"
        required
        value={password}
        onChange={(e) => setPassword(e.target.value)}
      />
      <div>
        <Checkbox checked={rememberMe} onChange={(e) => setRememberMe(e.target.checked)}>
          {t('signIn.rememberMe')}
        </Checkbox>
        <p className="mt-1 pl-8 text-sm text-gray-600">{t('signIn.rememberMeHint')}</p>
      </div>
      <ErrorMessage error={attempt.error} />
      <Button busy={attempt.isPending}>{t('signIn.submit')}</Button>
      <p className="flex justify-between gap-4 underline">
        <Link to="/reset">{t('signIn.forgot')}</Link>
        <Link to="/signup">{t('signIn.create')}</Link>
      </p>
    </form>
  )
}
