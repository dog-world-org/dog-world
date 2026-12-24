import { Clock, MapPin, MessageCircle, Navigation, Phone } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { CheckedBadge } from '../../components/ui'
import { dial, PLAIN, PRIMARY } from '../../components/styles'
import { directions, hoursToday, openNow, type Place } from '../../data/directory'

/** Open, closed or unknown, said in words. Unchecked hours are only "reported". */
export function OpenState({ place, now }: { place: Place; now: Date }) {
  const { t } = useTranslation()
  const open = openNow(place, now)
  const today = hoursToday(place, now)
  let text = t('directory.hoursUnknown')
  let tone = 'text-muted'
  if (place.is24x7) {
    text = t(place.verified ? 'directory.allDay' : 'directory.allDayReported')
    tone = 'text-ok-ink'
  } else if (open === true) {
    text = t('directory.openNow', { hours: today })
    tone = 'text-ok-ink'
  } else if (open === false) {
    text = t('directory.closedNow', { hours: today ?? t('directory.closedToday') })
    tone = 'text-danger-ink'
  }
  return (
    <p className={`flex items-center gap-1.5 font-medium ${tone}`}>
      <Clock aria-hidden size={16} /> {text}
    </p>
  )
}

/** A directory entry as a card with call, WhatsApp and directions. */
export default function PlaceSummary({ place, now, km }: { place: Place; now: Date; km?: number }) {
  const { t } = useTranslation()
  return (
    <li className="rounded-2xl bg-surface p-4 ring-1 ring-hairline">
      <div className="mb-1 flex flex-wrap items-center gap-2 text-sm text-muted">
        <span className="rounded-full bg-primary-soft px-2.5 py-0.5 font-medium text-primary-ink">
          {t(`directory.types.${place.type}`)}
        </span>
        <CheckedBadge checked={place.verified} />
        {km !== undefined && (
          <span>
            {t(place.locationApprox ? 'directory.kmApprox' : 'directory.km', { km: km.toFixed(1) })}
          </span>
        )}
      </div>
      <h2 className="text-lg font-bold">
        <Link to={`/directory/${place.slug}`} className="hover:underline">
          {place.name}
        </Link>
      </h2>
      {place.area && (
        <p className="flex items-center gap-1.5 text-muted">
          <MapPin aria-hidden size={16} /> {place.area}
        </p>
      )}
      <OpenState place={place} now={now} />
      <div className="mt-3 flex flex-wrap gap-2">
        {place.phones.slice(0, 1).map((number) => (
          <a
            key={number}
            href={`tel:${dial(number)}`}
            className={PRIMARY}
            aria-label={t('directory.callPlace', { name: place.name, number })}
          >
            <Phone aria-hidden size={18} /> {t('directory.call')}
          </a>
        ))}
        {place.whatsapp && (
          <a
            href={`https://wa.me/${dial(place.whatsapp).replace('+', '')}`}
            className={PLAIN}
            aria-label={t('emergency.whatsappTo', { name: place.name })}
          >
            <MessageCircle aria-hidden size={18} /> {t('emergency.whatsapp')}
          </a>
        )}
        <a
          href={directions(place)}
          target="_blank"
          rel="noreferrer"
          className={PLAIN}
          aria-label={t('emergency.directionsTo', { name: place.name })}
        >
          <Navigation aria-hidden size={18} /> {t('emergency.directions')}
        </a>
      </div>
    </li>
  )
}
