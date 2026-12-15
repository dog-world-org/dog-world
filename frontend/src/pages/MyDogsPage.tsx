import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { IdCard, Plus } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { Checkbox, Field } from '../components/form'
import { PageHeader, SampleNotice } from '../components/ui'
import { ACCENT, PLAIN } from '../components/styles'
import { addDog, age, dueSoon, loadDogs, type Dog } from '../data/dogs'
import DueList from './healthcard/DueList'

/** Health Card: my dogs, and what is due soon for all of them. Private to the owner. */
export default function MyDogsPage() {
  const { t } = useTranslation()
  const dogs = useQuery({ queryKey: ['dogs'], queryFn: loadDogs })
  const [adding, setAdding] = useState(false)
  const today = new Date()
  const due = dogs.data ? dueSoon(dogs.data, today) : []

  return (
    <>
      <PageHeader icon={IdCard} title={t('healthCard.heading')} intro={t('healthCard.intro')} />
      <SampleNotice />

      {due.length > 0 && (
        <section
          aria-labelledby="due"
          className="mb-8 rounded-2xl bg-surface p-5 ring-1 ring-hairline"
        >
          <h2 id="due" className="mb-1 text-xl font-bold">
            {t('healthCard.dueHeading')}
          </h2>
          <DueList items={due} />
        </section>
      )}

      <div className="mb-3 flex items-center justify-between">
        <h2 className="text-xl font-bold">{t('healthCard.myDogs')}</h2>
        {!adding && (
          <button type="button" onClick={() => setAdding(true)} className={ACCENT}>
            <Plus aria-hidden size={20} /> {t('healthCard.add')}
          </button>
        )}
      </div>
      {adding && <AddDogForm onDone={() => setAdding(false)} />}
      <ul className="grid gap-4 sm:grid-cols-2">
        {dogs.data?.map((dog) => (
          <DogCardLink key={dog.id} dog={dog} today={today} />
        ))}
      </ul>
      {dogs.data?.length === 0 && !adding && <p className="text-muted">{t('healthCard.none')}</p>}
    </>
  )
}

function DogCardLink({ dog, today }: { dog: Dog; today: Date }) {
  const { t } = useTranslation()
  const { years, months } = age(dog.birthDate, today)
  const due = dueSoon([dog], today, 14).length
  return (
    <li>
      <Link
        to={`/account/dogs/${dog.id}`}
        className="flex items-center gap-4 rounded-2xl bg-surface p-4 ring-1 ring-hairline hover:ring-primary"
      >
        <span
          className="display grid size-16 shrink-0 place-items-center rounded-2xl text-3xl text-ink/70"
          style={{ background: dog.photoTone }}
          aria-hidden
        >
          {dog.name.charAt(0)}
        </span>
        <span className="min-w-0 flex-1">
          <span className="block text-xl font-bold">{dog.name}</span>
          <span className="block text-muted">
            {dog.breed}, {t('healthCard.age', { years, months })}
          </span>
          {due > 0 ? (
            <span className="mt-1 inline-block rounded-full bg-warn-soft px-2.5 py-0.5 text-sm font-semibold text-warn-ink">
              {t('healthCard.dueCount', { count: due })}
            </span>
          ) : (
            <span className="mt-1 inline-block rounded-full bg-ok-soft px-2.5 py-0.5 text-sm font-semibold text-ok-ink">
              {t('healthCard.upToDate')}
            </span>
          )}
        </span>
      </Link>
    </li>
  )
}

function AddDogForm({ onDone }: { onDone: () => void }) {
  const { t } = useTranslation()
  const client = useQueryClient()
  const [name, setName] = useState('')
  const [breed, setBreed] = useState('')
  const [sex, setSex] = useState<Dog['sex']>('FEMALE')
  const [birthDate, setBirthDate] = useState('')
  const [sterilised, setSterilised] = useState(false)
  const save = useMutation({
    mutationFn: addDog,
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: ['dogs'] })
      onDone()
    },
  })

  return (
    <form
      onSubmit={(event) => {
        event.preventDefault()
        save.mutate({
          name: name.trim(),
          breed: breed.trim() || 'Indie',
          sex,
          birthDate,
          sterilised,
        })
      }}
      className="mb-6 space-y-4 rounded-2xl bg-surface p-5 ring-1 ring-hairline"
    >
      <h3 className="text-lg font-bold">{t('healthCard.addHeading')}</h3>
      <Field
        label={t('healthCard.fields.name')}
        value={name}
        onChange={(event) => setName(event.target.value)}
        required
        maxLength={60}
      />
      <Field
        label={t('healthCard.fields.breed')}
        hint={t('healthCard.fields.breedHint')}
        value={breed}
        onChange={(event) => setBreed(event.target.value)}
        maxLength={60}
      />
      <fieldset>
        <legend className="mb-1 font-medium">{t('healthCard.fields.sex')}</legend>
        <div className="flex gap-4">
          {(['FEMALE', 'MALE'] as const).map((option) => (
            <label key={option} className="flex min-h-11 items-center gap-2">
              <input
                type="radio"
                name="sex"
                className="size-5"
                checked={sex === option}
                onChange={() => setSex(option)}
              />
              {t(`healthCard.sex.${option}`)}
            </label>
          ))}
        </div>
      </fieldset>
      <Field
        label={t('healthCard.fields.birthDate')}
        type="date"
        value={birthDate}
        onChange={(event) => setBirthDate(event.target.value)}
        required
      />
      <Checkbox checked={sterilised} onChange={(event) => setSterilised(event.target.checked)}>
        {t('healthCard.fields.sterilised')}
      </Checkbox>
      <div className="flex gap-2">
        <button type="submit" className={ACCENT} disabled={save.isPending}>
          {t('healthCard.save')}
        </button>
        <button type="button" className={PLAIN} onClick={onDone}>
          {t('common.cancel')}
        </button>
      </div>
    </form>
  )
}
