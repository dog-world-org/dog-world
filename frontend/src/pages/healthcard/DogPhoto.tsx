import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Camera, Trash2 } from 'lucide-react'
import { useRef, type ChangeEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { PLAIN } from '../../components/styles'
import { loadPhoto, removePhoto, uploadPhoto, type Dog } from '../../data/dogs'

/** The dog's photo, or its first letter on a soft colour when there is none. */
export function DogPicture({ dog, className }: { dog: Dog; className: string }) {
  const photo = useQuery({
    queryKey: ['dog-photo', dog.id, dog.photoMediaId],
    // An address for the picture in this tab. One per photo version, so the few made are not let go.
    queryFn: async () => URL.createObjectURL(await loadPhoto(dog.id)),
    enabled: dog.photoMediaId !== null,
    staleTime: Infinity,
  })
  const url = dog.photoMediaId !== null ? photo.data : null

  if (url) return <img src={url} alt="" className={`${className} object-cover`} />
  return (
    <span
      className={`${className} display grid place-items-center text-ink/70`}
      style={{ background: dog.photoTone }}
      aria-hidden
    >
      {dog.name.charAt(0)}
    </span>
  )
}

/** Add, change or remove the photo. Only the owner sees these. */
export function PhotoControls({ dog }: { dog: Dog }) {
  const { t } = useTranslation()
  const client = useQueryClient()
  const input = useRef<HTMLInputElement>(null)
  const saved = (changed: Dog) => {
    client.setQueryData(['dog', String(dog.id)], changed)
    void client.invalidateQueries({ queryKey: ['dogs'] })
  }
  const upload = useMutation({
    mutationFn: (file: File) => uploadPhoto(dog.id, file),
    onSuccess: saved,
  })
  const remove = useMutation({ mutationFn: () => removePhoto(dog.id), onSuccess: saved })
  const busy = upload.isPending || remove.isPending

  function chosen(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (file) upload.mutate(file)
  }

  const failed = upload.error ?? remove.error
  const code = (failed as { code?: string } | null)?.code
  return (
    <div className="flex flex-wrap items-center gap-2">
      <label htmlFor="dog-photo" className="sr-only">
        {t('healthCard.photo.choose')}
      </label>
      <input
        ref={input}
        id="dog-photo"
        type="file"
        accept="image/jpeg,image/png"
        className="sr-only"
        onChange={chosen}
        disabled={busy}
      />
      <button
        type="button"
        className={PLAIN}
        onClick={() => input.current?.click()}
        disabled={busy}
      >
        <Camera aria-hidden size={18} />
        {upload.isPending
          ? t('healthCard.photo.sending')
          : dog.photoMediaId
            ? t('healthCard.photo.change')
            : t('healthCard.photo.add')}
      </button>
      {dog.photoMediaId !== null && (
        <button type="button" className={PLAIN} onClick={() => remove.mutate()} disabled={busy}>
          <Trash2 aria-hidden size={18} /> {t('healthCard.photo.remove')}
        </button>
      )}
      {failed && (
        <p role="alert" className="w-full text-danger-ink">
          {t(`healthCard.photo.errors.${code}`, {
            defaultValue: t('healthCard.photo.errors.other'),
          })}
        </p>
      )}
      <p className="w-full text-sm text-muted">{t('healthCard.photo.privacy')}</p>
    </div>
  )
}
