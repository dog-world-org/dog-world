import { useQuery } from '@tanstack/react-query'
import { Printer } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, useParams } from 'react-router'
import Logo from '../components/Logo'
import { PRIMARY } from '../components/styles'
import { loadDog } from '../data/dogs'
import NotFoundPage from './NotFoundPage'

const date = (value: string) =>
  new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium' }).format(new Date(value))

/** A one-page card to print (or save as PDF) for the vet or for travel. */
export default function DogCardPage() {
  const { t } = useTranslation()
  const { id = '' } = useParams()
  const dog = useQuery({ queryKey: ['dog', id], queryFn: () => loadDog(Number(id)) })
  if (dog.isPending) return <p role="status">{t('common.loading')}</p>
  if (!dog.data) return <NotFoundPage />
  const item = dog.data

  return (
    <>
      <div className="no-print mb-4 flex flex-wrap items-center justify-between gap-2">
        <Link
          to={`/account/dogs/${item.id}`}
          className="inline-flex min-h-11 items-center text-primary"
        >
          {t('healthCard.backTo', { name: item.name })}
        </Link>
        <button type="button" onClick={() => window.print()} className={PRIMARY}>
          <Printer aria-hidden size={18} /> {t('healthCard.printNow')}
        </button>
      </div>
      <article className="mx-auto max-w-2xl rounded-2xl bg-surface p-6 ring-1 ring-hairline print:ring-0">
        <header className="mb-4 flex items-center justify-between border-b border-hairline pb-4">
          <div>
            <p className="text-sm text-muted">{t('healthCard.heading')}</p>
            <h1 className="display text-4xl">{item.name}</h1>
            <p>
              {[
                item.breed,
                item.sex && t(`healthCard.sex.${item.sex}`),
                item.birthDate &&
                  t('healthCard.born', { date: date(item.birthDate) }) +
                    (item.birthDateIsApprox ? ` ${t('healthCard.approx')}` : ''),
              ]
                .filter(Boolean)
                .join(', ')}
            </p>
          </div>
          <Logo size={48} />
        </header>
        <dl className="mb-4 grid grid-cols-2 gap-2 text-sm">
          <div>
            <dt className="text-muted">{t('healthCard.microchip')}</dt>
            <dd className="font-semibold">{item.microchip ?? '—'}</dd>
          </div>
          <div>
            <dt className="text-muted">{t('healthCard.fields.sterilised')}</dt>
            <dd className="font-semibold">{t(item.sterilised ? 'common.yes' : 'common.no')}</dd>
          </div>
          <div>
            <dt className="text-muted">{t('healthCard.allergies')}</dt>
            <dd className="font-semibold">{item.allergies.join(', ') || '—'}</dd>
          </div>
          <div>
            <dt className="text-muted">{t('healthCard.conditions')}</dt>
            <dd className="font-semibold">{item.conditions.join(', ') || '—'}</dd>
          </div>
        </dl>
        <h2 className="mb-1 font-bold">{t('healthCard.tabs.vaccines')}</h2>
        <table className="mb-4 w-full text-left text-sm">
          <thead>
            <tr className="border-b border-hairline">
              <th className="py-1">{t('healthCard.vaccine')}</th>
              <th>{t('healthCard.givenOn')}</th>
              <th>{t('healthCard.nextDue')}</th>
            </tr>
          </thead>
          <tbody>
            {item.vaccinations.map((v) => (
              <tr key={v.name} className="border-b border-hairline">
                <td className="py-1">{v.name}</td>
                <td>{date(v.givenOn)}</td>
                <td>{v.nextDue ? date(v.nextDue) : '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        <h2 className="mb-1 font-bold">{t('healthCard.tabs.parasites')}</h2>
        <table className="mb-4 w-full text-left text-sm">
          <tbody>
            {item.parasites.map((p) => (
              <tr key={p.product + p.givenOn} className="border-b border-hairline">
                <td className="py-1">{t(`healthCard.parasite.${p.type}`)}</td>
                <td>{date(p.givenOn)}</td>
                <td>{p.nextDue ? date(p.nextDue) : '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        <p className="text-sm">
          <span className="text-muted">{t('healthCard.regularVet')}:</span>{' '}
          {item.vet ? `${item.vet.name}, ${item.vet.clinic}, ${item.vet.phone}` : '—'}
        </p>
        <p className="text-sm">
          <span className="text-muted">{t('healthCard.emergencyContact')}:</span>{' '}
          {item.emergencyContact
            ? `${item.emergencyContact.name}, ${item.emergencyContact.phone}`
            : '—'}
        </p>
        <p className="mt-4 text-xs text-muted">
          {t('healthCard.printedFrom', { date: date(new Date().toISOString()) })}
        </p>
      </article>
    </>
  )
}
