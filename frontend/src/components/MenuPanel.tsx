import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { GROUPS, SECTIONS } from '../nav'

/** Every section, grouped by what people come for. Used by the desktop "Explore" menu and the phone "More" sheet. */
export default function MenuPanel({ onPick }: { onPick: () => void }) {
  const { t } = useTranslation()

  return (
    <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
      {GROUPS.map((group) => (
        <section key={group} aria-labelledby={`menu-${group}`}>
          <h2 id={`menu-${group}`} className="mb-2 text-sm font-semibold text-muted">
            {t(`nav.groups.${group}`)}
          </h2>
          <ul className="space-y-1">
            {SECTIONS.filter((item) => item.group === group).map((item) => (
              <li key={item.id}>
                <Link
                  to={item.path}
                  onClick={onPick}
                  className="flex min-h-11 items-center gap-3 rounded-xl px-2 hover:bg-primary-soft"
                >
                  <item.icon
                    aria-hidden
                    size={20}
                    className={item.id === 'emergency' ? 'text-danger' : 'text-primary'}
                  />
                  <span className="font-medium">{t(`nav.${item.id}.label`)}</span>
                </Link>
              </li>
            ))}
          </ul>
        </section>
      ))}
    </div>
  )
}
