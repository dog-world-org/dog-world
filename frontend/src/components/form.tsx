import { useId, useState, type InputHTMLAttributes, type ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { ApiError } from '../api'

type FieldProps = InputHTMLAttributes<HTMLInputElement> & { label: string; hint?: string }

const INPUT = 'w-full rounded-lg border border-gray-400 p-3'

export function Field({ label, hint, ...input }: FieldProps) {
  const id = useId()
  return (
    <div>
      <label htmlFor={id} className="mb-1 block font-medium">
        {label}
      </label>
      <input
        id={id}
        className={INPUT}
        aria-describedby={hint ? `${id}-hint` : undefined}
        {...input}
      />
      {hint && (
        <p id={`${id}-hint`} className="mt-1 text-sm text-gray-600">
          {hint}
        </p>
      )}
    </div>
  )
}

export function PasswordField({ label, hint, ...input }: FieldProps) {
  const id = useId()
  const [shown, setShown] = useState(false)
  const { t } = useTranslation()

  return (
    <div>
      <label htmlFor={id} className="mb-1 block font-medium">
        {label}
      </label>
      <div className="flex gap-2">
        <input
          id={id}
          className={INPUT}
          type={shown ? 'text' : 'password'}
          aria-describedby={hint ? `${id}-hint` : undefined}
          {...input}
        />
        <button
          type="button"
          className="rounded-lg border border-gray-400 px-3"
          aria-pressed={shown}
          onClick={() => setShown(!shown)}
        >
          {shown ? t('common.hide') : t('common.show')}
        </button>
      </div>
      {hint && (
        <p id={`${id}-hint`} className="mt-1 text-sm text-gray-600" aria-live="polite">
          {hint}
        </p>
      )}
    </div>
  )
}

type CheckboxProps = InputHTMLAttributes<HTMLInputElement> & { children: ReactNode }

export function Checkbox({ children, ...input }: CheckboxProps) {
  return (
    <label className="flex items-start gap-3">
      <input type="checkbox" className="mt-1 size-5" {...input} />
      <span>{children}</span>
    </label>
  )
}

export function Button({ busy, children }: { busy?: boolean; children: ReactNode }) {
  return (
    <button
      type="submit"
      disabled={busy}
      className="rounded-lg bg-teal-800 px-4 py-3 font-semibold text-white disabled:opacity-60"
    >
      {children}
    </button>
  )
}

/** Shows what went wrong, and reads it out to screen readers. */
export function ErrorMessage({ error }: { error: unknown }) {
  const { t } = useTranslation()
  if (!error) return null

  const code = error instanceof ApiError ? error.code : 'unknown'
  return (
    <p role="alert" className="rounded-lg bg-red-50 p-3 text-red-800">
      {t([`errors.${code}`, 'errors.unknown'])}
    </p>
  )
}
