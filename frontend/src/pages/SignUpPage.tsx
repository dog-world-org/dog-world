import { useMutation } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { publicPost } from '../api'
import { Button, Checkbox, ErrorMessage, Field, PasswordField } from '../components/form'
import { passwordStrength } from '../passwordStrength'

export default function SignUpPage() {
  const { t } = useTranslation()
  const [form, setForm] = useState({
    email: '',
    displayName: '',
    password: '',
    adult: false,
    privacyAccepted: false,
  })
  const signUp = useMutation({ mutationFn: () => publicPost('/api/v1/auth/signup', form) })

  function submit(event: FormEvent) {
    event.preventDefault()
    signUp.mutate()
  }

  if (signUp.isSuccess) {
    return (
      <div className="mx-auto max-w-sm space-y-4">
        <h1 className="text-2xl font-bold">{t('signUp.doneHeading')}</h1>
        <p role="status">{t('signUp.done')}</p>
        <Link to="/signin" className="underline">
          {t('signIn.heading')}
        </Link>
      </div>
    )
  }

  return (
    <form onSubmit={submit} className="mx-auto max-w-sm space-y-4">
      <h1 className="text-2xl font-bold">{t('signUp.heading')}</h1>
      <Field
        label={t('fields.email')}
        type="email"
        autoComplete="email"
        required
        maxLength={254}
        value={form.email}
        onChange={(e) => setForm({ ...form, email: e.target.value })}
      />
      <Field
        label={t('fields.displayName')}
        autoComplete="name"
        required
        maxLength={80}
        value={form.displayName}
        onChange={(e) => setForm({ ...form, displayName: e.target.value })}
      />
      <PasswordField
        label={t('fields.password')}
        autoComplete="new-password"
        required
        minLength={10}
        maxLength={128}
        hint={t(`strength.${passwordStrength(form.password)}`)}
        value={form.password}
        onChange={(e) => setForm({ ...form, password: e.target.value })}
      />
      <Checkbox
        required
        checked={form.adult}
        onChange={(e) => setForm({ ...form, adult: e.target.checked })}
      >
        {t('signUp.adult')}
      </Checkbox>
      <Checkbox
        required
        checked={form.privacyAccepted}
        onChange={(e) => setForm({ ...form, privacyAccepted: e.target.checked })}
      >
        {t('signUp.privacy')}{' '}
        <Link to="/privacy" target="_blank" className="underline">
          {t('signUp.privacyLink')}
        </Link>
      </Checkbox>
      <ErrorMessage error={signUp.error} />
      <Button busy={signUp.isPending}>{t('signUp.submit')}</Button>
    </form>
  )
}
