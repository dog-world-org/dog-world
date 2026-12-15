import { useQuery } from '@tanstack/react-query'
import { BadgeCheck, FileText, Inbox, LayoutDashboard, MapPin, Settings, Users } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useAuth } from '../auth/useAuth'
import { CheckedBadge, SampleNotice } from '../components/ui'
import { ADMIN_USERS, allowedActions, SUGGESTIONS } from '../data/admin'
import { loadPlaces } from '../data/directory'
import { GUIDES } from '../data/firstAid'
import { FOODS } from '../data/foods'
import { BREEDS } from '../data/breeds'

const SECTIONS = [
  { id: 'dashboard', icon: LayoutDashboard },
  { id: 'places', icon: MapPin },
  { id: 'content', icon: FileText },
  { id: 'suggestions', icon: Inbox },
  { id: 'users', icon: Users },
  { id: 'settings', icon: Settings },
] as const
type SectionId = (typeof SECTIONS)[number]['id']

const SMALL = 'min-h-10 rounded-lg px-3 text-sm font-semibold'

/** The admin panel for OWNER and ADMIN. The server checks every action again (AccessPolicy). */
export default function AdminPage() {
  const { t } = useTranslation()
  const [open, setOpen] = useState<SectionId>('dashboard')

  return (
    <div className="lg:grid lg:grid-cols-[14rem_1fr] lg:gap-8">
      <aside className="mb-6">
        <h1 className="display mb-4 text-4xl">{t('admin.heading')}</h1>
        <nav
          aria-label={t('admin.sections')}
          className="-mx-4 flex gap-1 overflow-x-auto px-4 lg:mx-0 lg:flex-col lg:px-0"
        >
          {SECTIONS.map(({ id, icon: Icon }) => (
            <button
              key={id}
              type="button"
              aria-current={open === id ? 'page' : undefined}
              onClick={() => setOpen(id)}
              className={`inline-flex min-h-11 shrink-0 items-center gap-2 rounded-xl px-3 font-semibold ${
                open === id ? 'bg-primary-soft text-primary-ink' : 'text-muted hover:text-ink'
              }`}
            >
              <Icon aria-hidden size={18} /> {t(`admin.nav.${id}`)}
            </button>
          ))}
        </nav>
      </aside>
      <section>
        <SampleNotice />
        {open === 'dashboard' && <Dashboard />}
        {open === 'places' && <Places />}
        {open === 'content' && <Content />}
        {open === 'suggestions' && <Suggestions />}
        {open === 'users' && <UsersList />}
        {open === 'settings' && <SiteSettings />}
      </section>
    </div>
  )
}

function Dashboard() {
  const { t } = useTranslation()
  const places = useQuery({ queryKey: ['places'], queryFn: loadPlaces })
  const unchecked = places.data?.filter((place) => !place.verified).length ?? 0
  const tiles = [
    { label: t('admin.stats.unchecked'), value: unchecked, note: t('admin.stats.uncheckedNote') },
    {
      label: t('admin.stats.suggestions'),
      value: SUGGESTIONS.length,
      note: t('admin.stats.suggestionsNote'),
    },
    {
      label: t('admin.stats.vetPending'),
      value: GUIDES.filter((guide) => !guide.reviewer).length,
      note: t('admin.stats.vetPendingNote'),
    },
    { label: t('admin.stats.users'), value: ADMIN_USERS.length, note: t('admin.stats.usersNote') },
  ]
  return (
    <>
      <h2 className="mb-4 text-2xl font-bold">{t('admin.nav.dashboard')}</h2>
      <ul className="grid gap-3 sm:grid-cols-2">
        {tiles.map((tile) => (
          <li key={tile.label} className="rounded-2xl bg-surface p-5 ring-1 ring-hairline">
            <p className="text-muted">{tile.label}</p>
            <p className="display text-5xl text-primary">{tile.value}</p>
            <p className="text-sm text-muted">{tile.note}</p>
          </li>
        ))}
      </ul>
    </>
  )
}

function Places() {
  const { t } = useTranslation()
  const places = useQuery({ queryKey: ['places'], queryFn: loadPlaces })
  return (
    <>
      <div className="mb-4 flex items-center justify-between gap-2">
        <h2 className="text-2xl font-bold">{t('admin.nav.places')}</h2>
        <button type="button" className={`${SMALL} bg-primary text-on-primary`}>
          {t('admin.addPlace')}
        </button>
      </div>
      <ul className="divide-y divide-hairline rounded-2xl bg-surface ring-1 ring-hairline">
        {places.data?.map((place) => (
          <li key={place.slug} className="flex flex-wrap items-center gap-3 px-4 py-3">
            <div className="min-w-0 flex-1">
              <p className="font-semibold">{place.name}</p>
              <p className="text-sm text-muted">
                {t(`directory.types.${place.type}`)}, {place.area ?? place.phones[0]}
              </p>
            </div>
            <CheckedBadge checked={place.verified} />
            <button type="button" className={`${SMALL} ring-1 ring-line`}>
              <BadgeCheck aria-hidden size={16} className="mr-1 inline" />
              {t('admin.markChecked')}
            </button>
            <button type="button" className={`${SMALL} text-primary`}>
              {t('admin.edit')}
            </button>
          </li>
        ))}
      </ul>
    </>
  )
}

function Content() {
  const { t } = useTranslation()
  const rows = [
    ...GUIDES.map((guide) => ({
      key: `g-${guide.slug}`,
      kind: t('nav.firstAid.label'),
      title: guide.title,
      state: guide.reviewer ? 'PUBLISHED' : 'IN_REVIEW',
    })),
    ...FOODS.slice(0, 5).map((food) => ({
      key: `f-${food.slug}`,
      kind: t('nav.foodChecker.label'),
      title: food.name,
      state: 'DRAFT',
    })),
    ...BREEDS.slice(0, 4).map((breed) => ({
      key: `b-${breed.slug}`,
      kind: t('nav.breeds.label'),
      title: breed.name,
      state: 'DRAFT',
    })),
  ]
  return (
    <>
      <h2 className="mb-4 text-2xl font-bold">{t('admin.nav.content')}</h2>
      <div className="overflow-x-auto rounded-2xl bg-surface ring-1 ring-hairline">
        <table className="w-full text-left">
          <thead className="text-sm text-muted">
            <tr>
              <th className="px-4 py-2">{t('admin.title')}</th>
              <th className="px-4 py-2">{t('admin.kind')}</th>
              <th className="px-4 py-2">{t('admin.state')}</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-hairline">
            {rows.map((row) => (
              <tr key={row.key}>
                <td className="px-4 py-2 font-medium">{row.title}</td>
                <td className="px-4 py-2 text-muted">{row.kind}</td>
                <td className="px-4 py-2">
                  <span className="rounded-full bg-primary-soft px-2.5 py-0.5 text-sm text-primary-ink">
                    {t(`admin.states.${row.state}`)}
                  </span>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  )
}

function Suggestions() {
  const { t } = useTranslation()
  return (
    <>
      <h2 className="mb-4 text-2xl font-bold">{t('admin.nav.suggestions')}</h2>
      <ul className="space-y-3">
        {SUGGESTIONS.map((item) => (
          <li key={item.id} className="rounded-2xl bg-surface p-4 ring-1 ring-hairline">
            <p className="text-sm text-muted">{item.target}</p>
            <p className="my-1">“{item.message}”</p>
            <p className="text-sm text-muted">{t('admin.from', { name: item.from })}</p>
            <div className="mt-3 flex gap-2">
              <button type="button" className={`${SMALL} bg-primary text-on-primary`}>
                {t('admin.accept')}
              </button>
              <button type="button" className={`${SMALL} ring-1 ring-line`}>
                {t('admin.reject')}
              </button>
            </div>
          </li>
        ))}
      </ul>
    </>
  )
}

function UsersList() {
  const { t } = useTranslation()
  const { user } = useAuth()
  const me = user?.role ?? 'USER'
  return (
    <>
      <h2 className="mb-1 text-2xl font-bold">{t('admin.nav.users')}</h2>
      <p className="mb-4 text-muted">
        {t(me === 'OWNER' ? 'admin.ownerRules' : 'admin.adminRules')}
      </p>
      <ul className="divide-y divide-hairline rounded-2xl bg-surface ring-1 ring-hairline">
        {ADMIN_USERS.map((person) => {
          const can = allowedActions(me, person)
          // An ADMIN does not see an OWNER's email (Phase1.md, section 3).
          const email = me === 'ADMIN' && person.role === 'OWNER' ? t('admin.hidden') : person.email
          return (
            <li key={person.id} className="flex flex-wrap items-center gap-3 px-4 py-3">
              <div className="min-w-0 flex-1">
                <p className="font-semibold">{person.displayName}</p>
                <p className="text-sm text-muted">{email}</p>
              </div>
              <span className="rounded-full bg-primary-soft px-2.5 py-0.5 text-sm font-semibold text-primary-ink">
                {person.role}
              </span>
              {person.status === 'DISABLED' && (
                <span className="rounded-full bg-warn-soft px-2.5 py-0.5 text-sm text-warn-ink">
                  {t('admin.disabled')}
                </span>
              )}
              {can.changeRole && (
                <button type="button" className={`${SMALL} ring-1 ring-line`}>
                  {t('admin.changeRole')}
                </button>
              )}
              {can.disable && (
                <button type="button" className={`${SMALL} ring-1 ring-line`}>
                  {t(person.status === 'DISABLED' ? 'admin.enable' : 'admin.disable')}
                </button>
              )}
              {can.remove && (
                <button type="button" className={`${SMALL} text-danger-ink`}>
                  {t('admin.delete')}
                </button>
              )}
            </li>
          )
        })}
      </ul>
    </>
  )
}

function SiteSettings() {
  const { t } = useTranslation()
  const settings = [
    ['dogworld.email.enabled', 'false'],
    ['dogworld.signin.max-failures-per-address', '20'],
    ['dogworld.cities', 'Bengaluru'],
  ]
  return (
    <>
      <h2 className="mb-4 text-2xl font-bold">{t('admin.nav.settings')}</h2>
      <ul className="divide-y divide-hairline rounded-2xl bg-surface ring-1 ring-hairline">
        {settings.map(([key, value]) => (
          <li key={key} className="flex flex-wrap items-center justify-between gap-2 px-4 py-3">
            <code className="text-sm">{key}</code>
            <span className="font-semibold">{value}</span>
          </li>
        ))}
      </ul>
    </>
  )
}
