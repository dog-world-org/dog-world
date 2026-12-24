import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { LoadFailed } from '../../components/ui'
import {
  addBreedPhoto,
  loadBreedPhotos,
  removeBreedPhoto,
  type BreedPhotoForm,
} from '../../data/admin'

const BOX = 'mt-1 block min-h-11 w-full rounded-lg border border-line bg-surface px-3 font-normal'
const EMPTY: BreedPhotoForm = { alt: '', credit: '', givenBy: '', givenOn: '', keptAt: '' }
const today = () => new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Kolkata' })

/**
 * Breed photos from partner NGOs (Rishi, 2026-12-24): each one only with written permission, and the
 * permission is recorded with the photo. The page shows the photo and its credit; the record stays here.
 */
export default function BreedPhotos({ breedId, name }: { breedId: number; name: string }) {
  const { t } = useTranslation()
  const client = useQueryClient()
  const key = ['admin', 'breed-photos', breedId]
  const photos = useQuery({ queryKey: key, queryFn: () => loadBreedPhotos(breedId) })
  const [file, setFile] = useState<File | null>(null)
  const [record, setRecord] = useState<BreedPhotoForm>(EMPTY)
  const changed = (list: unknown) => client.setQueryData(key, list)
  const add = useMutation({
    mutationFn: () => addBreedPhoto(breedId, file!, record),
    onSuccess: (list) => {
      changed(list)
      setFile(null)
      setRecord(EMPTY)
    },
  })
  const remove = useMutation({
    mutationFn: (mediaId: number) => removeBreedPhoto(breedId, mediaId),
    onSuccess: changed,
  })

  function submit(event: FormEvent) {
    event.preventDefault()
    if (file) add.mutate()
  }

  const field = (name: keyof BreedPhotoForm, type = 'text', hint = true) => (
    <label htmlFor={`photo-${name}`} className="block font-semibold">
      {t(`admin.photos.${name}`)}
      <input
        id={`photo-${name}`}
        type={type}
        required
        max={type === 'date' ? today() : undefined}
        maxLength={name === 'keptAt' ? 300 : name === 'alt' ? 200 : 120}
        value={record[name]}
        onChange={(event) => setRecord({ ...record, [name]: event.target.value })}
        aria-describedby={hint ? `photo-${name}-hint` : undefined}
        className={BOX}
      />
      {hint && (
        <span id={`photo-${name}-hint`} className="text-sm font-normal text-muted">
          {t(`admin.photos.${name}Hint`)}
        </span>
      )}
    </label>
  )

  const failed = add.error ?? remove.error
  const code = (failed as { code?: string } | null)?.code
  return (
    <section
      aria-label={t('admin.photos.heading', { name })}
      className="mt-2 space-y-3 rounded-xl bg-surface p-3 ring-1 ring-hairline"
    >
      <h3 className="font-bold">{t('admin.photos.heading', { name })}</h3>
      {photos.isError && <LoadFailed onRetry={() => photos.refetch()} />}
      {photos.data?.length === 0 && <p className="text-muted">{t('admin.photos.none')}</p>}
      <ul className="space-y-2">
        {photos.data?.map((photo) => (
          <li key={photo.mediaId} className="flex flex-wrap items-center gap-3">
            <img
              src={`/api/v1/media/public/${photo.mediaId}`}
              alt={photo.alt}
              className="h-16 w-24 rounded-lg object-cover"
            />
            <span className="min-w-0 flex-1 text-sm">
              <span className="block font-semibold">{photo.credit}</span>
              {t('admin.photos.permission', photo)}
            </span>
            <button
              type="button"
              onClick={() => remove.mutate(photo.mediaId)}
              disabled={remove.isPending}
              className="min-h-10 rounded-lg px-3 text-sm font-semibold ring-1 ring-line"
            >
              {t('admin.photos.remove')}
            </button>
          </li>
        ))}
      </ul>
      <form onSubmit={submit} className="space-y-3">
        <p className="text-sm text-warn-ink">{t('admin.photos.rule')}</p>
        <label htmlFor="photo-file" className="block font-semibold">
          {t('admin.photos.file')}
          <input
            id="photo-file"
            type="file"
            required
            accept="image/jpeg,image/png"
            onChange={(event) => setFile(event.target.files?.[0] ?? null)}
            className="mt-1 block"
          />
        </label>
        {field('alt')}
        {field('credit')}
        {field('givenBy')}
        {field('givenOn', 'date', false)}
        {field('keptAt')}
        {failed && (
          <p role="alert" className="text-danger-ink">
            {t(`admin.photos.errors.${code}`, { defaultValue: t('admin.photos.errors.other') })}
          </p>
        )}
        <button
          type="submit"
          disabled={add.isPending}
          className="min-h-11 rounded-xl bg-primary px-4 font-semibold text-on-primary"
        >
          {t('admin.photos.add')}
        </button>
      </form>
    </section>
  )
}
