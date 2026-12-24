import { useQuery } from '@tanstack/react-query'
import { Phone, Printer } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useParams } from 'react-router'
import { Notice, Tabs } from '../components/ui'
import { dial, PLAIN } from '../components/styles'
import { age, dueSoon, loadDog, type Dog } from '../data/dogs'
import DueList from './healthcard/DueList'
import NotFoundPage from './NotFoundPage'

const TABS = ['overview', 'vaccines', 'parasites', 'health', 'weight', 'vet'] as const
type Tab = (typeof TABS)[number]

const date = (value: string) =>
  new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium' }).format(new Date(value))

/** One dog's Health Card, in tabs. Only its owner can see it. */
export default function DogPage() {
  const { t } = useTranslation()
  const { id = '' } = useParams()
  const [tab, setTab] = useState<Tab>('overview')
  const dog = useQuery({ queryKey: ['dog', id], queryFn: () => loadDog(Number(id)) })

  if (dog.isPending) return <p role="status">{t('common.loading')}</p>
  if (!dog.data) return <NotFoundPage />
  const item = dog.data
  const howOld = age(item.birthDate, new Date())

  return (
    <>
      <Link to="/account/dogs" className="mb-2 inline-flex min-h-11 items-center text-primary">
        {t('healthCard.back')}
      </Link>
      <header className="mb-6 flex flex-wrap items-center gap-4">
        <span
          className="display grid size-20 place-items-center rounded-3xl text-4xl text-ink/70"
          style={{ background: item.photoTone }}
          aria-hidden
        >
          {item.name.charAt(0)}
        </span>
        <div className="flex-1">
          <h1 className="display text-4xl">{item.name}</h1>
          <p className="text-muted">
            {[
              item.breed,
              item.sex && t(`healthCard.sex.${item.sex}`),
              howOld &&
                t('healthCard.age', howOld) +
                  (item.birthDateIsApprox ? ` ${t('healthCard.approx')}` : ''),
            ]
              .filter(Boolean)
              .join(', ')}
          </p>
        </div>
        <Link to={`/account/dogs/${item.id}/card`} className={PLAIN}>
          <Printer aria-hidden size={18} /> {t('healthCard.print')}
        </Link>
      </header>

      <Tabs
        label={t('healthCard.tabsLabel')}
        tabs={TABS.map((one) => ({ id: one, label: t(`healthCard.tabs.${one}`) }))}
        current={tab}
        onChange={setTab}
      />
      <div role="tabpanel" className="mt-4">
        {tab === 'overview' && <Overview dog={item} />}
        {tab === 'vaccines' && (
          <Rows
            empty={t('healthCard.noVaccines')}
            rows={item.vaccinations.map((v) => ({
              key: v.name,
              title: v.name,
              lines: [
                t('healthCard.given', { date: date(v.givenOn) }),
                v.nextDue ? t('healthCard.next', { date: date(v.nextDue) }) : null,
                v.vet,
              ],
            }))}
          />
        )}
        {tab === 'parasites' && (
          <Rows
            empty={t('healthCard.noParasites')}
            rows={item.parasites.map((p) => ({
              key: p.product + p.givenOn,
              title: `${t(`healthCard.parasite.${p.type}`)}: ${p.product}`,
              lines: [
                t('healthCard.given', { date: date(p.givenOn) }),
                p.nextDue ? t('healthCard.next', { date: date(p.nextDue) }) : null,
              ],
            }))}
          />
        )}
        {tab === 'health' && <Health dog={item} />}
        {tab === 'weight' && (
          <Rows
            empty={t('healthCard.noWeights')}
            rows={[...item.weights]
              .reverse()
              .map((w) => ({ key: w.date, title: `${w.kg} kg`, lines: [date(w.date)] }))}
          />
        )}
        {tab === 'vet' && (
          <div className="space-y-4">
            <Contact
              title={t('healthCard.regularVet')}
              person={
                item.vet && { name: `${item.vet.name}, ${item.vet.clinic}`, phone: item.vet.phone }
              }
            />
            <Contact title={t('healthCard.emergencyContact')} person={item.emergencyContact} />
          </div>
        )}
        <button type="button" className={`${PLAIN} mt-6`}>
          {t('healthCard.addEntry')}
        </button>
      </div>
    </>
  )
}

function Overview({ dog }: { dog: Dog }) {
  const { t } = useTranslation()
  const due = dueSoon([dog], new Date())
  const facts = [
    [t('healthCard.fields.sterilised'), t(dog.sterilised ? 'common.yes' : 'common.no')],
    [t('healthCard.microchip'), dog.microchip ?? t('healthCard.notRecorded')],
    [t('healthCard.colour'), dog.colour || t('healthCard.notRecorded')],
    [
      t('healthCard.latestWeight'),
      dog.weights.at(-1) ? `${dog.weights.at(-1)!.kg} kg` : t('healthCard.notRecorded'),
    ],
  ]
  return (
    <div className="space-y-6">
      {due.length > 0 && (
        <section className="rounded-2xl bg-surface p-4 ring-1 ring-hairline">
          <h2 className="font-bold">{t('healthCard.dueHeading')}</h2>
          <DueList items={due} showDog={false} />
        </section>
      )}
      <dl className="grid grid-cols-2 gap-px overflow-hidden rounded-2xl bg-hairline ring-1 ring-hairline">
        {facts.map(([term, value]) => (
          <div key={term} className="bg-surface p-4">
            <dt className="text-sm text-muted">{term}</dt>
            <dd className="font-semibold">{value}</dd>
          </div>
        ))}
      </dl>
      {dog.allergies.length > 0 && (
        <Notice kind="warn">
          <p className="font-semibold">
            {t('healthCard.allergies')}: {dog.allergies.join(', ')}
          </p>
        </Notice>
      )}
      <Notice kind="info">
        <p>{t('healthCard.notAdvice')}</p>
      </Notice>
    </div>
  )
}

function Health({ dog }: { dog: Dog }) {
  const { t } = useTranslation()
  const list = (title: string, items: string[]) => (
    <section>
      <h2 className="mb-1 font-bold">{title}</h2>
      {items.length ? (
        <ul className="list-disc pl-5">
          {items.map((one) => (
            <li key={one}>{one}</li>
          ))}
        </ul>
      ) : (
        <p className="text-muted">{t('healthCard.noneRecorded')}</p>
      )}
    </section>
  )
  return (
    <div className="space-y-5">
      {list(t('healthCard.allergies'), dog.allergies)}
      {list(t('healthCard.conditions'), dog.conditions)}
      {list(
        t('healthCard.medicines'),
        dog.medicines.map((m) => `${m.name}: ${m.dose}`),
      )}
    </div>
  )
}

function Rows({
  rows,
  empty,
}: {
  rows: { key: string; title: string; lines: (string | null)[] }[]
  empty: string
}) {
  if (rows.length === 0) return <p className="text-muted">{empty}</p>
  return (
    <ul className="divide-y divide-hairline rounded-2xl bg-surface ring-1 ring-hairline">
      {rows.map((row) => (
        <li key={row.key} className="px-4 py-3">
          <p className="font-semibold">{row.title}</p>
          {row.lines.filter(Boolean).map((line) => (
            <p key={line} className="text-sm text-muted">
              {line}
            </p>
          ))}
        </li>
      ))}
    </ul>
  )
}

function Contact({
  title,
  person,
}: {
  title: string
  person: { name: string; phone: string } | null
}) {
  const { t } = useTranslation()
  return (
    <section className="rounded-2xl bg-surface p-4 ring-1 ring-hairline">
      <h2 className="text-sm text-muted">{title}</h2>
      {person ? (
        <>
          <p className="font-semibold">{person.name}</p>
          <a
            href={`tel:${dial(person.phone)}`}
            className="inline-flex min-h-11 items-center gap-1.5 font-semibold text-primary"
          >
            <Phone aria-hidden size={16} /> {person.phone}
          </a>
        </>
      ) : (
        <p className="text-muted">{t('healthCard.notRecorded')}</p>
      )}
    </section>
  )
}
