import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { authFetch } from '../../auth/session'
import { ErrorMessage } from '../../components/form'
import { LoadFailed } from '../../components/ui'
import { fromText, read, toText, write, type Field, type Form } from './fields'
import { blank, FIELDS, slugFrom, type EditKind } from './specs'

const BOX = 'mt-1 block min-h-11 w-full rounded-lg border border-line bg-surface px-3 font-normal'

/**
 * Add (id null) or edit one place, guide, food or breed. Loads the stored form, shows the fields
 * for its kind, and saves it whole. The server checks everything again.
 */
export default function Editor({
  kind,
  id,
  onDone,
}: {
  kind: EditKind
  id: number | null
  onDone: () => void
}) {
  const { t } = useTranslation()
  const stored = useQuery({
    queryKey: ['admin', 'edit', kind, id],
    queryFn: async () =>
      id === null
        ? blank(kind)
        : (await authFetch<{ form: Form }>(`/api/v1/admin/${kind}/${id}`)).form,
    staleTime: Infinity,
  })
  if (stored.isPending) return <p role="status">{t('common.loading')}</p>
  if (stored.isError) return <LoadFailed onRetry={() => stored.refetch()} />
  return <EditForm kind={kind} id={id} start={stored.data} onDone={onDone} />
}

function EditForm({
  kind,
  id,
  start,
  onDone,
}: {
  kind: EditKind
  id: number | null
  start: Form
  onDone: () => void
}) {
  const { t } = useTranslation()
  const client = useQueryClient()
  const fields = FIELDS[kind]
  // The text in each box, so a half-typed line is not tidied away while typing.
  const [texts, setTexts] = useState<Record<string, string>>(() =>
    Object.fromEntries(
      fields.map((field) => [field.path, toText(field.type, read(start, field.path))]),
    ),
  )
  const [checks, setChecks] = useState<Record<string, boolean>>(() =>
    Object.fromEntries(
      fields
        .filter((field) => field.type === 'checkbox')
        .map((field) => [field.path, String(read(start, field.path)) === 'true']),
    ),
  )

  const current = (): Form => {
    let form = start
    for (const field of fields) {
      if (field.type === 'checkbox') {
        const on = checks[field.path]
        // Settings inside "details" are stored as text, as in the seeded rows.
        form = write(form, field.path, field.path.startsWith('details.') ? String(on) : on)
      } else {
        form = write(form, field.path, fromText(field.type, texts[field.path]))
      }
    }
    if (FIELDS[kind].some((field) => field.path === 'slug') && !form.slug)
      form = { ...form, slug: slugFrom(String(form.name ?? form.title ?? '')) }
    return form
  }

  const save = useMutation({
    mutationFn: () =>
      id === null
        ? authFetch(`/api/v1/admin/${kind}`, 'POST', current())
        : authFetch(`/api/v1/admin/${kind}/${id}`, 'PUT', current()),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: ['admin'] })
      onDone()
    },
  })

  const shown = (field: Field) => !field.when || field.when(current())

  return (
    <form
      onSubmit={(event) => {
        event.preventDefault()
        save.mutate()
      }}
      className="space-y-4 rounded-2xl bg-surface p-5 ring-1 ring-hairline"
    >
      <h3 className="text-xl font-bold">
        {t(id === null ? `admin.add.${kind}` : `admin.editTitle.${kind}`)}
      </h3>
      {fields.filter(shown).map((field) => (
        <FieldBox
          key={field.path}
          field={field}
          text={texts[field.path] ?? ''}
          checked={checks[field.path] ?? false}
          onText={(value) => setTexts({ ...texts, [field.path]: value })}
          onCheck={(value) => setChecks({ ...checks, [field.path]: value })}
        />
      ))}
      <ErrorMessage error={save.error} />
      <div className="flex gap-2">
        <button
          type="submit"
          disabled={save.isPending}
          className="min-h-11 rounded-xl bg-primary px-4 font-semibold text-on-primary"
        >
          {t('admin.save')}
        </button>
        <button
          type="button"
          onClick={onDone}
          className="min-h-11 rounded-xl px-4 font-semibold ring-1 ring-line"
        >
          {t('common.cancel')}
        </button>
      </div>
    </form>
  )
}

function FieldBox({
  field,
  text,
  checked,
  onText,
  onCheck,
}: {
  field: Field
  text: string
  checked: boolean
  onText: (value: string) => void
  onCheck: (value: boolean) => void
}) {
  const id = `edit-${field.path}`
  const described = field.hint ? `${id}-hint` : undefined
  const hint = field.hint && (
    <span id={described} className="block text-sm text-muted">
      {field.hint}
    </span>
  )
  if (field.type === 'checkbox')
    return (
      <label className="flex min-h-11 items-center gap-2 font-semibold">
        <input
          type="checkbox"
          className="size-5"
          checked={checked}
          onChange={(e) => onCheck(e.target.checked)}
        />
        {field.label}
      </label>
    )
  const multiline = ['textarea', 'lines', 'sources', 'health', 'hours'].includes(field.type)
  return (
    <div>
      <label htmlFor={id} className="block font-semibold">
        {field.label}
      </label>
      {hint}
      {field.type === 'select' ? (
        <select
          id={id}
          aria-describedby={described}
          value={text}
          required={field.required}
          onChange={(e) => onText(e.target.value)}
          className={BOX}
        >
          {field.options?.map((option) => (
            <option key={option} value={option}>
              {option || '–'}
            </option>
          ))}
        </select>
      ) : multiline ? (
        <textarea
          id={id}
          aria-describedby={described}
          value={text}
          required={field.required}
          rows={field.type === 'textarea' ? 4 : 3}
          onChange={(e) => onText(e.target.value)}
          className={`${BOX} py-2`}
        />
      ) : (
        <input
          id={id}
          aria-describedby={described}
          type={field.type === 'number' ? 'number' : field.type === 'date' ? 'date' : 'text'}
          step={field.type === 'number' ? 'any' : undefined}
          value={text}
          required={field.required}
          pattern={field.pattern}
          onChange={(e) => onText(e.target.value)}
          className={BOX}
        />
      )}
    </div>
  )
}
