import { BadgeCheck, Info, TriangleExclamationPoint, type LucideIcon } from 'lucide-react'
import type { ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'

/** Small building blocks shared by every page. Colours come only from index.css. */

export function PageHeader({
  icon: Icon,
  title,
  intro,
  children,
}: {
  icon?: LucideIcon
  title: string
  intro?: string
  children?: ReactNode
}) {
  return (
    <header className="mb-6 space-y-3">
      <div className="flex items-center gap-3">
        {Icon && (
          <span className="grid size-12 shrink-0 place-items-center rounded-2xl bg-primary-soft text-primary-ink">
            <Icon aria-hidden size={26} strokeWidth={2.2} />
          </span>
        )}
        <h1 className="display text-3xl sm:text-4xl">{title}</h1>
      </div>
      {intro && <p className="max-w-prose text-lg text-muted">{intro}</p>}
      {children}
    </header>
  )
}

const NOTICE = {
  warn: { box: 'bg-warn-soft text-warn-ink', icon: TriangleExclamationPoint },
  danger: { box: 'bg-danger-soft text-danger-ink', icon: TriangleExclamationPoint },
  info: { box: 'bg-primary-soft text-primary-ink', icon: Info },
  ok: { box: 'bg-ok-soft text-ok-ink', icon: BadgeCheck },
}

/** A coloured box. It always has an icon and words, never colour alone. */
export function Notice({
  kind,
  children,
  className = '',
}: {
  kind: keyof typeof NOTICE
  children: ReactNode
  className?: string
}) {
  const { box, icon: Icon } = NOTICE[kind]
  return (
    <div className={`flex gap-3 rounded-xl p-4 ${box} ${className}`}>
      <Icon aria-hidden size={20} className="mt-0.5 shrink-0" />
      <div className="space-y-1">{children}</div>
    </div>
  )
}

/** Marks a page whose content is made up for the UI review and is not yet from the server. */
export function SampleNotice() {
  const { t } = useTranslation()
  return (
    <p className="mb-6 rounded-xl border border-dashed border-line px-4 py-2 text-sm text-muted">
      {t('common.sample')}
    </p>
  )
}

/** Whether Dog World has checked an entry itself. */
export function CheckedBadge({ checked }: { checked: boolean }) {
  const { t } = useTranslation()
  return checked ? (
    <span className="inline-flex items-center gap-1 rounded-full bg-ok-soft px-2.5 py-0.5 text-sm font-medium text-ok-ink">
      <BadgeCheck aria-hidden size={16} /> {t('common.checked')}
    </span>
  ) : (
    <span className="inline-flex items-center gap-1 rounded-full bg-warn-soft px-2.5 py-0.5 text-sm font-medium text-warn-ink">
      <TriangleExclamationPoint aria-hidden size={16} /> {t('common.notChecked')}
    </span>
  )
}

/** A choice that can be switched on and off, such as a filter. */
export function Chip({
  on,
  onClick,
  children,
}: {
  on: boolean
  onClick: () => void
  children: ReactNode
}) {
  return (
    <button
      type="button"
      aria-pressed={on}
      onClick={onClick}
      className={`min-h-11 shrink-0 rounded-full border px-4 font-medium transition-colors ${
        on
          ? 'border-primary bg-primary text-on-primary'
          : 'border-hairline bg-surface text-ink hover:border-line'
      }`}
    >
      {children}
    </button>
  )
}

/** Tabs as a row of links or buttons. `current` is the id of the open one. */
export function Tabs<T extends string>({
  label,
  tabs,
  current,
  onChange,
}: {
  label: string
  tabs: { id: T; label: string }[]
  current: T
  onChange: (id: T) => void
}) {
  return (
    <div role="tablist" aria-label={label} className="-mx-4 flex gap-1 overflow-x-auto px-4 pb-1">
      {tabs.map((tab) => (
        <button
          key={tab.id}
          type="button"
          role="tab"
          aria-selected={tab.id === current}
          onClick={() => onChange(tab.id)}
          className={`min-h-11 shrink-0 rounded-full px-4 font-semibold ${
            tab.id === current ? 'bg-primary-soft text-primary-ink' : 'text-muted hover:text-ink'
          }`}
        >
          {tab.label}
        </button>
      ))}
    </div>
  )
}

/** A large tappable link to another part of the site. */
export function Tile({
  to,
  icon: Icon,
  title,
  about,
}: {
  to: string
  icon: LucideIcon
  title: string
  about: string
}) {
  return (
    <Link
      to={to}
      className="group flex items-start gap-3 rounded-2xl border border-hairline bg-surface p-4 hover:border-primary"
    >
      <span className="grid size-11 shrink-0 place-items-center rounded-xl bg-primary-soft text-primary-ink group-hover:bg-primary group-hover:text-on-primary">
        <Icon aria-hidden size={22} />
      </span>
      <span>
        <span className="block font-semibold">{title}</span>
        <span className="block text-sm text-muted">{about}</span>
      </span>
    </Link>
  )
}
