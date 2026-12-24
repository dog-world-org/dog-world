import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  BadgeCheck,
  FileText,
  Inbox,
  LayoutDashboard,
  MapPin,
  Settings,
  ShoppingBag,
  Users,
} from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useAuth } from '../auth/useAuth'
import BreedPhotos from './admin/BreedPhotos'
import Editor from './admin/Editor'
import { ErrorMessage } from '../components/form'
import { CheckedBadge, ListStatus, LoadFailed } from '../components/ui'
import {
  allowedActions,
  changeContentStatus,
  changeRole,
  changeSiteSetting,
  deleteUser,
  changedFields,
  loadAdminPlaces,
  loadContent,
  loadShopLinks,
  changeShopStatus,
  loadDashboard,
  loadRevisions,
  loadSiteSettings,
  loadSuggestions,
  loadTechnicalSettings,
  loadUsers,
  markChecked,
  markUnchecked,
  changePlaceStatus,
  recordVetReview,
  reviewSuggestion,
  setEnabled,
  type CheckMethod,
  type ContentKind,
  type ContentStatus,
  type ShopRow,
  type Role,
} from '../data/admin'

const SECTIONS = [
  { id: 'dashboard', icon: LayoutDashboard },
  { id: 'places', icon: MapPin },
  { id: 'content', icon: FileText },
  { id: 'shop', icon: ShoppingBag },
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
        {open === 'dashboard' && <Dashboard />}
        {open === 'places' && <Places />}
        {open === 'content' && <Content />}
        {open === 'shop' && <Shop />}
        {open === 'suggestions' && <Suggestions />}
        {open === 'users' && <UsersList />}
        {open === 'settings' && <SiteSettings />}
      </section>
    </div>
  )
}

function Dashboard() {
  const { t } = useTranslation()
  const stats = useQuery({ queryKey: ['admin', 'dashboard'], queryFn: loadDashboard })
  if (stats.isError) return <LoadFailed onRetry={() => stats.refetch()} />
  const tiles = [
    {
      label: t('admin.stats.unchecked'),
      value: stats.data?.uncheckedPlaces,
      note: t('admin.stats.uncheckedNote'),
    },
    {
      label: t('admin.stats.suggestions'),
      value: stats.data?.openSuggestions,
      note: t('admin.stats.suggestionsNote'),
    },
    {
      label: t('admin.stats.vetPending'),
      value: stats.data?.firstAidWaitingForVet,
      note: t('admin.stats.vetPendingNote'),
    },
    { label: t('admin.stats.users'), value: stats.data?.users, note: t('admin.stats.usersNote') },
  ]
  return (
    <>
      <h2 className="mb-4 text-2xl font-bold">{t('admin.nav.dashboard')}</h2>
      <ul className="grid gap-3 sm:grid-cols-2">
        {tiles.map((tile) => (
          <li key={tile.label} className="rounded-2xl bg-surface p-5 ring-1 ring-hairline">
            <p className="text-muted">{tile.label}</p>
            <p className="display text-5xl text-primary">{tile.value ?? '…'}</p>
            <p className="text-sm text-muted">{tile.note}</p>
          </li>
        ))}
      </ul>
    </>
  )
}

/** Runs an admin action, then reloads everything the admin panel shows. */
function useAdminAction<A>(action: (args: A) => Promise<unknown>) {
  const client = useQueryClient()
  return useMutation({
    mutationFn: action,
    onSuccess: () => client.invalidateQueries({ queryKey: ['admin'] }),
  })
}

const METHODS: CheckMethod[] = ['PHONE', 'VISIT', 'EMAIL', 'OFFICIAL_LIST', 'WEBSITE']

function Places() {
  const { t } = useTranslation()
  const { user } = useAuth()
  const [uncheckedOnly, setUncheckedOnly] = useState(true)
  const [words, setWords] = useState('')
  const [method, setMethod] = useState<CheckMethod>('PHONE')
  const places = useQuery({
    queryKey: ['admin', 'places', uncheckedOnly, words],
    queryFn: () => loadAdminPlaces(uncheckedOnly, words),
  })
  const check = useAdminAction((id: number) =>
    markChecked(id, user?.displayName ?? 'admin', method),
  )
  const uncheck = useAdminAction(markUnchecked)
  const status = useAdminAction(({ id, to }: { id: number; to: 'PUBLISHED' | 'DRAFT' }) =>
    changePlaceStatus(id, to),
  )
  const [editing, setEditing] = useState<number | 'new' | null>(null)
  return (
    <>
      <div className="mb-2 flex flex-wrap items-center justify-between gap-2">
        <h2 className="text-2xl font-bold">{t('admin.nav.places')}</h2>
        <button
          type="button"
          onClick={() => setEditing('new')}
          className={`${SMALL} bg-primary text-on-primary`}
        >
          {t('admin.add.places')}
        </button>
      </div>
      <p className="mb-4 text-muted">{t('admin.placesHelp')}</p>
      {editing !== null && (
        <div className="mb-6">
          <Editor
            kind="places"
            id={editing === 'new' ? null : editing}
            onDone={() => setEditing(null)}
          />
        </div>
      )}
      <div className="mb-4 flex flex-wrap items-center gap-3">
        <input
          type="search"
          value={words}
          onChange={(event) => setWords(event.target.value)}
          placeholder={t('admin.searchPlaces')}
          aria-label={t('admin.searchPlaces')}
          className="min-h-11 flex-1 rounded-xl border border-line bg-surface px-3"
        />
        <label className="inline-flex min-h-11 items-center gap-2">
          <input
            type="checkbox"
            checked={uncheckedOnly}
            onChange={(event) => setUncheckedOnly(event.target.checked)}
          />
          {t('admin.uncheckedOnly')}
        </label>
        <label className="inline-flex min-h-11 items-center gap-2">
          {t('admin.checkedHow')}
          <select
            value={method}
            onChange={(event) => setMethod(event.target.value as CheckMethod)}
            className="min-h-11 rounded-xl border border-line bg-surface px-2"
          >
            {METHODS.map((option) => (
              <option key={option} value={option}>
                {t(`admin.methods.${option}`)}
              </option>
            ))}
          </select>
        </label>
      </div>
      <ErrorMessage error={check.error ?? uncheck.error ?? status.error} />
      {places.isError && <LoadFailed onRetry={() => places.refetch()} />}
      {places.data?.items.length === 0 && <p className="text-muted">{t('admin.nothingHere')}</p>}
      <ul className="divide-y divide-hairline rounded-2xl bg-surface ring-1 ring-hairline">
        {places.data?.items.map((place) => (
          <li key={place.id} className="flex flex-wrap items-center gap-3 px-4 py-3">
            <div className="min-w-0 flex-1 basis-56">
              <a href={`/directory/${place.slug}`} className="font-semibold hover:underline">
                {place.name}
              </a>
              <p className="text-sm text-muted">
                {[t(`directory.types.${place.type}`), place.area].filter(Boolean).join(', ')}
              </p>
            </div>
            <CheckedBadge checked={place.verified} />
            {place.verified ? (
              <button
                type="button"
                onClick={() => uncheck.mutate(place.id)}
                className={`${SMALL} ring-1 ring-line`}
              >
                {t('admin.markUnchecked')}
              </button>
            ) : (
              <button
                type="button"
                onClick={() => check.mutate(place.id)}
                className={`${SMALL} bg-primary text-on-primary`}
              >
                <BadgeCheck aria-hidden size={16} className="mr-1 inline" />
                {t('admin.markChecked')}
              </button>
            )}
            <button
              type="button"
              onClick={() =>
                status.mutate({
                  id: place.id,
                  to: place.status === 'PUBLISHED' ? 'DRAFT' : 'PUBLISHED',
                })
              }
              className={`${SMALL} ring-1 ring-line`}
            >
              {t(place.status === 'PUBLISHED' ? 'admin.hide' : 'admin.publish')}
            </button>
            <button
              type="button"
              onClick={() => setEditing(place.id)}
              className={`${SMALL} text-primary`}
            >
              {t('admin.edit')}
            </button>
            <History kind="places" id={place.id} />
          </li>
        ))}
      </ul>
    </>
  )
}

/** Shop links: add, edit, publish or hide. Each link is a partner's page; we never sell anything. */
function Shop() {
  const { t } = useTranslation()
  const [words, setWords] = useState('')
  const [editing, setEditing] = useState<number | 'new' | null>(null)
  const rows = useQuery({
    queryKey: ['admin', 'shop-links', words],
    queryFn: () => loadShopLinks(words),
  })
  const change = useAdminAction(({ id, status }: { id: number; status: ShopRow['status'] }) =>
    changeShopStatus(id, status),
  )
  return (
    <>
      <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
        <h2 className="text-2xl font-bold">{t('admin.nav.shop')}</h2>
        <button
          type="button"
          onClick={() => setEditing('new')}
          className={`${SMALL} bg-primary text-on-primary`}
        >
          {t('admin.add.shop-links')}
        </button>
      </div>
      {editing !== null && (
        <div className="mb-6">
          <Editor
            key={`shop-${editing}`}
            kind="shop-links"
            id={editing === 'new' ? null : editing}
            onDone={() => setEditing(null)}
          />
        </div>
      )}
      <input
        type="search"
        value={words}
        onChange={(event) => setWords(event.target.value)}
        placeholder={t('admin.searchShop')}
        aria-label={t('admin.searchShop')}
        className="mb-4 min-h-10 w-full rounded-xl border border-line bg-surface px-3"
      />
      <ErrorMessage error={change.error} />
      <ListStatus query={{ ...rows, data: rows.data?.items }} empty={t('admin.noShopLinks')} />
      <ul className="divide-y divide-hairline rounded-2xl bg-surface ring-1 ring-hairline">
        {rows.data?.items.map((link) => (
          <li key={link.id} className="flex flex-wrap items-center gap-2 px-4 py-3">
            <span className="min-w-0 flex-1">
              <span className="block font-medium">{link.title}</span>
              <span className="block text-sm text-muted">
                {link.partner} ·{' '}
                {t(`shop.category.${link.category.toLowerCase()}`, { defaultValue: link.category })}{' '}
                · {t(`admin.states.${link.status}`)}
              </span>
            </span>
            {link.status === 'PUBLISHED' ? (
              <button
                type="button"
                onClick={() => change.mutate({ id: link.id, status: 'DRAFT' })}
                className={`${SMALL} ring-1 ring-line`}
              >
                {t('admin.hide')}
              </button>
            ) : (
              <button
                type="button"
                onClick={() => change.mutate({ id: link.id, status: 'PUBLISHED' })}
                className={`${SMALL} bg-primary text-on-primary`}
              >
                {t('admin.publish')}
              </button>
            )}
            <button
              type="button"
              onClick={() => setEditing(link.id)}
              className={`${SMALL} text-primary`}
            >
              {t('admin.edit')}
            </button>
            <History kind="shop-links" id={link.id} />
          </li>
        ))}
      </ul>
    </>
  )
}

const KINDS: ContentKind[] = ['articles', 'foods', 'breeds']

function Content() {
  const { t } = useTranslation()
  const [kind, setKind] = useState<ContentKind>('articles')
  const [words, setWords] = useState('')
  const [waitingOnly, setWaitingOnly] = useState(false)
  const [editing, setEditing] = useState<number | 'new' | null>(null)
  const [photosOf, setPhotosOf] = useState<number | null>(null)
  const rows = useQuery({
    queryKey: ['admin', 'content', kind, words],
    queryFn: () => loadContent(kind, words),
  })
  const change = useAdminAction(({ id, status }: { id: number; status: ContentStatus }) =>
    changeContentStatus(kind, id, status),
  )
  return (
    <>
      <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
        <h2 className="text-2xl font-bold">{t('admin.nav.content')}</h2>
        <button
          type="button"
          onClick={() => setEditing('new')}
          className={`${SMALL} bg-primary text-on-primary`}
        >
          {t(`admin.add.${kind}`)}
        </button>
      </div>
      {editing !== null && (
        <div className="mb-6">
          <Editor
            key={`${kind}-${editing}`}
            kind={kind}
            id={editing === 'new' ? null : editing}
            onDone={() => setEditing(null)}
          />
        </div>
      )}
      <div className="mb-4 flex flex-wrap items-center gap-2">
        {KINDS.map((option) => (
          <button
            key={option}
            type="button"
            aria-pressed={kind === option}
            onClick={() => setKind(option)}
            className={`${SMALL} ${kind === option ? 'bg-primary text-on-primary' : 'ring-1 ring-line'}`}
          >
            {t(`admin.kinds.${option}`)}
          </button>
        ))}
        <input
          type="search"
          value={words}
          onChange={(event) => setWords(event.target.value)}
          placeholder={t('admin.searchContent')}
          aria-label={t('admin.searchContent')}
          className="min-h-10 flex-1 rounded-xl border border-line bg-surface px-3"
        />
        <label className="inline-flex min-h-10 items-center gap-2">
          <input
            type="checkbox"
            checked={waitingOnly}
            onChange={(event) => setWaitingOnly(event.target.checked)}
          />
          {t('admin.waitingForVet')}
        </label>
      </div>
      <ErrorMessage error={change.error} />
      {rows.isError && <LoadFailed onRetry={() => rows.refetch()} />}
      <div className="overflow-x-auto rounded-2xl bg-surface ring-1 ring-hairline">
        <table className="w-full text-left">
          <thead className="text-sm text-muted">
            <tr>
              <th className="px-4 py-2">{t('admin.title')}</th>
              <th className="px-4 py-2">{t('admin.kind')}</th>
              <th className="px-4 py-2">{t('admin.state')}</th>
              <th className="px-4 py-2">
                <span className="sr-only">{t('admin.actions')}</span>
              </th>
            </tr>
          </thead>
          <tbody className="divide-y divide-hairline">
            {rows.data?.items
              .filter((row) => !waitingOnly || row.vetReviewPending)
              .map((row) => (
                <tr key={row.id}>
                  <td className="px-4 py-2 font-medium">
                    {row.title}
                    {row.vetReviewPending && (
                      <span className="ml-2 text-sm text-warn-ink">{t('review.vetPending')}</span>
                    )}
                    <div className="flex flex-wrap gap-1">
                      <button
                        type="button"
                        onClick={() => setEditing(row.id)}
                        className={`${SMALL} text-primary`}
                      >
                        {t('admin.edit')}
                      </button>
                      <History kind={kind} id={row.id} />
                      {row.vetReviewPending && <VetReviewForm kind={kind} id={row.id} />}
                      {kind === 'breeds' && (
                        <button
                          type="button"
                          aria-expanded={photosOf === row.id}
                          onClick={() => setPhotosOf(photosOf === row.id ? null : row.id)}
                          className={`${SMALL} text-primary`}
                        >
                          {t('admin.photos.open')}
                        </button>
                      )}
                    </div>
                    {kind === 'breeds' && photosOf === row.id && (
                      <BreedPhotos breedId={row.id} name={row.title} />
                    )}
                  </td>
                  <td className="px-4 py-2 text-muted">{row.kind}</td>
                  <td className="px-4 py-2">
                    <span className="rounded-full bg-primary-soft px-2.5 py-0.5 text-sm text-primary-ink">
                      {t(`admin.states.${row.status}`)}
                    </span>
                  </td>
                  <td className="px-4 py-2 text-right">
                    {row.status === 'PUBLISHED' ? (
                      <button
                        type="button"
                        onClick={() => change.mutate({ id: row.id, status: 'IN_REVIEW' })}
                        className={`${SMALL} ring-1 ring-line`}
                      >
                        {t('admin.unpublish')}
                      </button>
                    ) : (
                      <button
                        type="button"
                        onClick={() => change.mutate({ id: row.id, status: 'PUBLISHED' })}
                        className={`${SMALL} bg-primary text-on-primary`}
                      >
                        {t('admin.publish')}
                      </button>
                    )}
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
  const queue = useQuery({ queryKey: ['admin', 'suggestions'], queryFn: loadSuggestions })
  const review = useAdminAction(({ id, status }: { id: number; status: 'ACCEPTED' | 'REJECTED' }) =>
    reviewSuggestion(id, status),
  )
  return (
    <>
      <h2 className="mb-4 text-2xl font-bold">{t('admin.nav.suggestions')}</h2>
      <ErrorMessage error={review.error} />
      {queue.isError && <LoadFailed onRetry={() => queue.refetch()} />}
      {queue.data?.items.length === 0 && <p className="text-muted">{t('admin.noSuggestions')}</p>}
      <ul className="space-y-3">
        {queue.data?.items.map(({ suggestion: item, from }) => (
          <li key={item.id} className="rounded-2xl bg-surface p-4 ring-1 ring-hairline">
            <p className="text-sm text-muted">{item.targetLabel ?? item.targetType}</p>
            <p className="my-1">“{item.message}”</p>
            <p className="text-sm text-muted">{t('admin.from', { name: from })}</p>
            <div className="mt-3 flex gap-2">
              <button
                type="button"
                onClick={() => review.mutate({ id: item.id, status: 'ACCEPTED' })}
                className={`${SMALL} bg-primary text-on-primary`}
              >
                {t('admin.accept')}
              </button>
              <button
                type="button"
                onClick={() => review.mutate({ id: item.id, status: 'REJECTED' })}
                className={`${SMALL} ring-1 ring-line`}
              >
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
  const me: Role = user?.role ?? 'USER'
  const people = useQuery({ queryKey: ['admin', 'users'], queryFn: loadUsers })
  const enable = useAdminAction(({ id, on }: { id: number; on: boolean }) => setEnabled(id, on))
  const role = useAdminAction(({ id, to }: { id: number; to: Role }) => changeRole(id, to))
  const remove = useAdminAction(deleteUser)
  const [confirming, setConfirming] = useState<number | null>(null)
  return (
    <>
      <h2 className="mb-1 text-2xl font-bold">{t('admin.nav.users')}</h2>
      <p className="mb-4 text-muted">
        {t(me === 'OWNER' ? 'admin.ownerRules' : 'admin.adminRules')}
      </p>
      <ErrorMessage error={enable.error ?? role.error ?? remove.error} />
      {people.isError && <LoadFailed onRetry={() => people.refetch()} />}
      <ul className="divide-y divide-hairline rounded-2xl bg-surface ring-1 ring-hairline">
        {people.data?.items.map((person) => {
          const can =
            person.id === user?.id
              ? { disable: false, remove: false, changeRole: false }
              : allowedActions(me, person)
          return (
            <li key={person.id} className="flex flex-wrap items-center gap-3 px-4 py-3">
              <div className="min-w-0 flex-1">
                <p className="font-semibold">{person.displayName}</p>
                <p className="text-sm text-muted">{person.email ?? t('admin.hidden')}</p>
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
                <select
                  aria-label={t('admin.changeRole')}
                  value={person.role}
                  onChange={(event) =>
                    role.mutate({ id: person.id, to: event.target.value as Role })
                  }
                  className="min-h-10 rounded-lg border border-line bg-surface px-2 text-sm"
                >
                  <option value="USER">USER</option>
                  <option value="ADMIN">ADMIN</option>
                </select>
              )}
              {can.disable && (
                <button
                  type="button"
                  onClick={() => enable.mutate({ id: person.id, on: person.status === 'DISABLED' })}
                  className={`${SMALL} ring-1 ring-line`}
                >
                  {t(person.status === 'DISABLED' ? 'admin.enable' : 'admin.disable')}
                </button>
              )}
              {can.remove &&
                (confirming === person.id ? (
                  <button
                    type="button"
                    onClick={() => remove.mutate(person.id)}
                    className={`${SMALL} bg-danger text-on-danger`}
                  >
                    {t('admin.confirmDelete', { name: person.displayName })}
                  </button>
                ) : (
                  <button
                    type="button"
                    onClick={() => setConfirming(person.id)}
                    className={`${SMALL} text-danger-ink`}
                  >
                    {t('admin.delete')}
                  </button>
                ))}
            </li>
          )
        })}
      </ul>
    </>
  )
}

function SiteSettings() {
  const { t } = useTranslation()
  const site = useQuery({ queryKey: ['admin', 'site-settings'], queryFn: loadSiteSettings })
  const technical = useQuery({ queryKey: ['admin', 'settings'], queryFn: loadTechnicalSettings })
  return (
    <>
      <h2 className="mb-4 text-2xl font-bold">{t('admin.nav.settings')}</h2>
      {site.data && <HomeNotice start={String(site.data['home.notice']?.text ?? '')} />}
      <h3 className="mt-8 mb-1 text-xl font-bold">{t('admin.technical')}</h3>
      <p className="mb-3 text-sm text-muted">{t('admin.technicalHelp')}</p>
      {technical.isError && <LoadFailed onRetry={() => technical.refetch()} />}
      <ul className="divide-y divide-hairline rounded-2xl bg-surface ring-1 ring-hairline">
        {technical.data?.map((setting) => (
          <li
            key={setting.key}
            className="flex flex-wrap items-center justify-between gap-2 px-4 py-3"
          >
            <span className="min-w-0">
              <code className="text-sm">{setting.key}</code>
              {setting.description && (
                <span className="block text-sm text-muted">{setting.description}</span>
              )}
            </span>
            <span className="font-semibold break-all">{setting.value}</span>
          </li>
        ))}
      </ul>
    </>
  )
}

/** A line shown at the top of the home page, such as "Heatwave: keep water bowls out". Empty hides it. */
function HomeNotice({ start }: { start: string }) {
  const { t } = useTranslation()
  const [text, setText] = useState(start)
  const save = useAdminAction((value: string) =>
    changeSiteSetting('home.notice', { text: value.trim(), tone: 'info' }),
  )
  return (
    <form
      onSubmit={(event) => {
        event.preventDefault()
        save.mutate(text)
      }}
      className="rounded-2xl bg-surface p-4 ring-1 ring-hairline"
    >
      <label htmlFor="home-notice" className="mb-1 block font-semibold">
        {t('admin.homeNotice')}
      </label>
      <p className="mb-2 text-sm text-muted">{t('admin.homeNoticeHelp')}</p>
      <textarea
        id="home-notice"
        value={text}
        maxLength={300}
        onChange={(event) => setText(event.target.value)}
        className="mb-2 min-h-20 w-full rounded-xl border border-line bg-surface p-3"
      />
      <ErrorMessage error={save.error} />
      <button type="submit" className={`${SMALL} bg-primary text-on-primary`}>
        {save.isSuccess ? t('admin.saved') : t('admin.save')}
      </button>
    </form>
  )
}

/** "History": who changed what and when, newest first. */
function History({ kind, id }: { kind: string; id: number }) {
  const { t } = useTranslation()
  const [open, setOpen] = useState(false)
  const revisions = useQuery({
    queryKey: ['admin', 'revisions', kind, id],
    queryFn: () => loadRevisions(kind, id),
    enabled: open,
  })
  if (!open)
    return (
      <button type="button" onClick={() => setOpen(true)} className={`${SMALL} text-primary`}>
        {t('admin.history')}
      </button>
    )
  return (
    <div className="basis-full text-sm">
      {revisions.isPending && <p role="status">{t('common.loading')}</p>}
      {revisions.isError && <LoadFailed onRetry={() => revisions.refetch()} />}
      {revisions.data?.length === 0 && <p className="text-muted">{t('admin.noHistory')}</p>}
      <ol className="space-y-1">
        {revisions.data?.map((revision, index, all) => {
          const changed = changedFields(revision, all[index + 1])
          return (
            <li key={revision.version} className="text-muted">
              {t('admin.revision', {
                version: revision.version,
                date: new Date(revision.savedAt).toLocaleString('en-IN', {
                  timeZone: 'Asia/Kolkata',
                  dateStyle: 'medium',
                  timeStyle: 'short',
                }),
                editor: revision.editorId ?? '–',
              })}
              {changed.length > 0 && `: ${changed.join(', ')}`}
            </li>
          )
        })}
      </ol>
    </div>
  )
}

/** Today in India, as yyyy-mm-dd, for a date box. */
const todayInIndia = () => new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Kolkata' })

/** After a vet has read the document: their name, registration number and the day they reviewed it. */
function VetReviewForm({ kind, id }: { kind: ContentKind; id: number }) {
  const { t } = useTranslation()
  const [open, setOpen] = useState(false)
  const [name, setName] = useState('')
  const [registrationNo, setRegistrationNo] = useState('')
  const [reviewedAt, setReviewedAt] = useState(todayInIndia)
  const save = useAdminAction(() => recordVetReview(kind, id, { name, registrationNo, reviewedAt }))
  if (!open)
    return (
      <button type="button" onClick={() => setOpen(true)} className={`${SMALL} text-primary`}>
        {t('admin.recordReview')}
      </button>
    )
  return (
    <form
      onSubmit={(event) => {
        event.preventDefault()
        save.mutate(undefined)
      }}
      className="mt-2 space-y-2 text-left"
    >
      <label className="block text-sm font-semibold">
        {t('admin.vetName')}
        <input
          value={name}
          required
          maxLength={120}
          onChange={(event) => setName(event.target.value)}
          className="mt-1 block min-h-10 w-full rounded-lg border border-line bg-surface px-2 font-normal"
        />
      </label>
      <label className="block text-sm font-semibold">
        {t('admin.vetNumber')}
        <input
          value={registrationNo}
          maxLength={40}
          onChange={(event) => setRegistrationNo(event.target.value)}
          className="mt-1 block min-h-10 w-full rounded-lg border border-line bg-surface px-2 font-normal"
        />
      </label>
      <label className="block text-sm font-semibold">
        {t('admin.reviewedOn')}
        <input
          type="date"
          value={reviewedAt}
          max={todayInIndia()}
          required
          onChange={(event) => setReviewedAt(event.target.value)}
          className="mt-1 block min-h-10 w-full rounded-lg border border-line bg-surface px-2 font-normal"
        />
      </label>
      <ErrorMessage error={save.error} />
      <button
        type="submit"
        disabled={save.isPending}
        className={`${SMALL} bg-primary text-on-primary`}
      >
        {t('admin.saveReview')}
      </button>
    </form>
  )
}
