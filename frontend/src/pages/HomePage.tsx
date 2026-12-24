import { useQuery } from '@tanstack/react-query'
import { HeartPulse, Phone, Siren } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { DogHead } from '../components/Logo'
import SearchBox from '../components/SearchBox'
import { Notice, Tile } from '../components/ui'
import { ACCENT, PLAIN } from '../components/styles'
import { loadBreed } from '../data/breeds'
import { dueSoon, loadDogs } from '../data/dogs'
import { usePublicSettings } from '../data/settings'
import { loadNgos } from '../data/support'
import { ROLE_IDS, ROLES, saveRole, savedRole, section, type Role } from '../nav'
import DueList from './healthcard/DueList'
import QuickFoodCheck from './food/QuickFoodCheck'

export default function HomePage() {
  const { t } = useTranslation()
  const [role, setRole] = useState<Role>(savedRole)
  const notice = usePublicSettings().data?.homeNotice

  const pick = (next: Role) => {
    setRole(next)
    saveRole(next)
  }

  return (
    <div className="space-y-10">
      {notice?.text && (
        <Notice kind={notice.tone === 'warn' ? 'warn' : 'info'}>
          <p>{notice.text}</p>
        </Notice>
      )}
      <section className="relative overflow-hidden rounded-3xl bg-primary-deep px-5 pt-8 pb-6 text-on-primary-deep sm:px-10 sm:pt-12 sm:pb-10">
        <Paws />
        <h1 className="display relative max-w-2xl text-5xl leading-[0.95] sm:text-7xl">
          {t('home.heading')}
        </h1>
        <p className="relative mt-4 max-w-xl text-lg opacity-90">{t('home.intro')}</p>

        <fieldset className="relative mt-8">
          <legend className="mb-3 text-lg font-semibold">{t('home.iAm')}</legend>
          <div className="-mx-5 flex gap-2 overflow-x-auto px-5 pb-1 sm:mx-0 sm:flex-wrap sm:px-0">
            {ROLE_IDS.map((id) => (
              <button
                key={id}
                type="button"
                aria-pressed={id === role}
                onClick={() => pick(id)}
                className={`min-h-12 shrink-0 rounded-full border-2 px-5 text-lg font-semibold transition-colors ${
                  id === role
                    ? 'border-on-primary-deep bg-on-primary-deep text-primary-deep'
                    : 'border-on-primary-deep/40 text-on-primary-deep hover:border-on-primary-deep'
                }`}
              >
                {t(`roles.${id}.name`)}
              </button>
            ))}
          </div>
        </fieldset>

        <div className="relative mt-6 max-w-xl text-ink">
          <SearchBox />
        </div>
      </section>

      <EmergencyCard />

      <section aria-labelledby="hub">
        <h2 id="hub" className="display text-3xl">
          {t(`roles.${role}.hub`)}
        </h2>
        <p className="mt-1 mb-4 text-muted">{t(`roles.${role}.about`)}</p>
        <ul className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {ROLES[role].map((id) => {
            const item = section(id)
            return (
              <li key={id}>
                <Tile
                  to={item.path}
                  icon={item.icon}
                  title={t(`nav.${id}.label`)}
                  about={t(`nav.${id}.about`)}
                />
              </li>
            )
          })}
        </ul>
      </section>

      <DueSoonPanel />

      <div className="grid gap-6 lg:grid-cols-2">
        <QuickFoodCheck />
        <FeaturedBreed />
      </div>

      <Partners />

      <section
        aria-labelledby="sewa"
        className="grid gap-6 border-t border-hairline pt-8 sm:grid-cols-3"
      >
        <h2 id="sewa" className="display text-3xl sm:col-span-3">
          {t('home.sewa.heading')}
        </h2>
        {(['money', 'checked', 'sale'] as const).map((point) => (
          <div key={point}>
            <h3 className="font-semibold">{t(`home.sewa.${point}.title`)}</h3>
            <p className="text-muted">{t(`home.sewa.${point}.text`)}</p>
          </div>
        ))}
      </section>
    </div>
  )
}

function EmergencyCard() {
  const { t } = useTranslation()
  return (
    <section
      aria-labelledby="hurt"
      className="flex flex-col gap-4 rounded-2xl border-2 border-danger bg-danger-soft p-5 sm:flex-row sm:items-center sm:justify-between"
    >
      <div className="flex items-start gap-3 text-danger-ink">
        <Siren aria-hidden size={28} className="mt-1 shrink-0" />
        <div>
          <h2 id="hurt" className="text-xl font-bold">
            {t('home.hurt.heading')}
          </h2>
          <p>{t('home.hurt.text')}</p>
        </div>
      </div>
      <div className="flex flex-wrap gap-2">
        <Link
          to="/emergency"
          className="inline-flex min-h-12 items-center gap-2 rounded-xl bg-danger px-5 font-semibold text-on-danger"
        >
          <Phone aria-hidden size={20} /> {t('home.hurt.call')}
        </Link>
        <Link to="/first-aid" className={PLAIN}>
          <HeartPulse aria-hidden size={20} /> {t('home.hurt.firstAid')}
        </Link>
      </div>
    </section>
  )
}

/** Signed-in people see what is due for their dogs; others are invited to start a Health Card. */
function DueSoonPanel() {
  const { t } = useTranslation()
  const { user } = useAuth()
  const dogs = useQuery({ queryKey: ['dogs'], queryFn: loadDogs, enabled: Boolean(user) })

  if (!user) {
    return (
      <section className="flex flex-col gap-4 rounded-2xl bg-accent-soft p-5 text-accent-ink sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-xl font-bold">{t('home.card.heading')}</h2>
          <p>{t('home.card.text')}</p>
        </div>
        <Link to="/account/dogs" className={ACCENT}>
          {t('home.card.start')}
        </Link>
      </section>
    )
  }
  const due = dogs.data ? dueSoon(dogs.data, new Date(), 14) : []
  if (due.length === 0) return null
  return (
    <section aria-labelledby="due" className="rounded-2xl border border-hairline bg-surface p-5">
      <h2 id="due" className="mb-3 text-xl font-bold">
        {t('healthCard.dueHeading')}
      </h2>
      <DueList items={due} />
    </section>
  )
}

function FeaturedBreed() {
  const { t } = useTranslation()
  const indie = useQuery({ queryKey: ['breed', 'indie'], queryFn: () => loadBreed('indie') })
  if (!indie.data) return null
  return (
    <section
      aria-labelledby="featured"
      className="overflow-hidden rounded-2xl border border-hairline bg-surface"
    >
      <div
        className="relative h-28 overflow-hidden"
        style={{ background: indie.data.tone }}
        aria-hidden
      >
        <DogHead className="absolute right-6 -bottom-6 h-32 text-ink opacity-20" />
      </div>
      <div className="space-y-2 p-5">
        <h2 id="featured" className="text-xl font-bold">
          {t('home.featured', { name: 'Indie' })}
        </h2>
        <p>{indie.data.tagline}</p>
        <p className="text-muted">{t('home.adopt')}</p>
        <Link
          to="/breeds/indie"
          className="inline-flex min-h-11 items-center font-semibold text-primary underline"
        >
          {t('home.readBreed', { name: 'Indie' })}
        </Link>
      </div>
    </section>
  )
}

function Partners() {
  const { t } = useTranslation()
  const ngos = useQuery({ queryKey: ['ngos'], queryFn: loadNgos })
  return (
    <section aria-labelledby="partners">
      <div className="mb-3 flex items-end justify-between gap-4">
        <h2 id="partners" className="display text-2xl sm:text-3xl">
          {t('home.partners')}
        </h2>
        <Link
          to="/support"
          className="inline-flex min-h-11 items-center font-semibold text-primary"
        >
          {t('home.allPartners')}
        </Link>
      </div>
      <ul className="-mx-4 flex gap-3 overflow-x-auto px-4 pb-2 lg:mx-0 lg:grid lg:grid-cols-5 lg:px-0">
        {ngos.data?.map((ngo) => (
          <li
            key={ngo.slug}
            className="w-64 shrink-0 rounded-2xl border border-hairline bg-surface p-4"
          >
            <p className="font-semibold">{ngo.name}</p>
            <p className="text-sm text-muted">{ngo.area}</p>
            <p className="mt-2 text-sm">{ngo.does.join(', ')}</p>
          </li>
        ))}
      </ul>
    </section>
  )
}

/** A loose trail of paw prints across the hero. Decoration only. */
function Paws() {
  const paw = (x: number, y: number, rotate: number, key: number) => (
    <g key={key} transform={`translate(${x} ${y}) rotate(${rotate})`}>
      <ellipse cx="0" cy="6" rx="7" ry="6" />
      <circle cx="-7" cy="-4" r="2.8" />
      <circle cx="-2.5" cy="-8" r="2.8" />
      <circle cx="2.5" cy="-8" r="2.8" />
      <circle cx="7" cy="-4" r="2.8" />
    </g>
  )
  const steps = [
    [40, 250, 70],
    [80, 205, 60],
    [100, 160, 65],
    [150, 130, 55],
    [170, 80, 50],
    [225, 60, 40],
    [240, 10, 35],
  ]
  return (
    <svg
      aria-hidden
      viewBox="0 0 280 280"
      className="pointer-events-none absolute -right-6 -bottom-6 w-64 fill-on-primary-deep opacity-15 sm:w-96"
    >
      {steps.map(([x, y, r], index) => paw(x, y, r, index))}
    </svg>
  )
}
