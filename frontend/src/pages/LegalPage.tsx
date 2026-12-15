import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { readReply } from '../api'
import ListingCard, { type Listing } from './listings/ListingCard'

type Faq = {
  slug: string
  question: string
  answer: string[]
  lastReviewed: string
  reviewedBy: string | null
  reviewedAt: string | null
  sources: { url: string; title: string | null; date: string | null }[]
}
type Contacts = { city: string; organisations: Listing[]; lawyers: Listing[] }

/** The first organisation with a number: only its call button gets the accent colour. */
const firstToCall = (list: Listing[]) => list.find((item) => item.phones.length > 0)

/** Legal help: a short FAQ and contacts. Open to everyone. */
export default function LegalPage() {
  const { t } = useTranslation()
  const faq = useQuery({
    queryKey: ['legal-faq'],
    queryFn: async () => readReply<Faq[]>(await fetch('/api/v1/legal/faq')),
    retry: 1,
  })
  const contacts = useQuery({
    queryKey: ['legal-contacts'],
    queryFn: async () => readReply<Contacts>(await fetch('/api/v1/legal/contacts')),
    retry: 1,
  })

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">{t('legal.heading')}</h1>
      <p className="rounded-lg bg-warn-soft p-4 font-semibold text-warn-ink">
        ⚠ {t('legal.notice')}
      </p>
      <p>
        {t('legal.emergencyHint')}{' '}
        <Link to="/emergency" className="underline">
          {t('legal.emergencyLink')}
        </Link>
      </p>

      <section aria-labelledby="faq" className="space-y-3">
        <h2 id="faq" className="text-xl font-semibold">
          {t('legal.faq')}
        </h2>
        {faq.isPending && <p role="status">{t('common.loading')}</p>}
        {faq.isError && <p role="alert">{t('legal.failed')}</p>}
        {faq.data?.map((item) => (
          <details key={item.slug} className="rounded-lg border border-line bg-surface p-4">
            <summary className="min-h-11 cursor-pointer text-lg font-semibold">
              {item.question}
            </summary>
            <div className="mt-3 space-y-3">
              {item.answer.map((paragraph) => (
                <p key={paragraph}>{paragraph}</p>
              ))}
              <p className="text-sm text-muted">
                {t('legal.lastReviewed', { date: item.lastReviewed })} ·{' '}
                {item.reviewedBy && item.reviewedAt
                  ? t('legal.reviewedBy', { name: item.reviewedBy, date: item.reviewedAt })
                  : t('legal.reviewPending')}
              </p>
              {item.sources.length > 0 && (
                <p className="text-sm">
                  {t('legal.sources')}:{' '}
                  {item.sources.map((source, index) => (
                    <span key={source.url}>
                      {index > 0 && '; '}
                      <a href={source.url} className="underline" target="_blank" rel="noreferrer">
                        {source.title ?? source.url}
                      </a>
                      {source.date && ` (${source.date})`}
                    </span>
                  ))}
                </p>
              )}
            </div>
          </details>
        ))}
      </section>

      <section aria-labelledby="contacts" className="space-y-3">
        <h2 id="contacts" className="text-xl font-semibold">
          {t('legal.contacts')}
        </h2>
        {contacts.isPending && <p role="status">{t('common.loading')}</p>}
        {contacts.isError && <p role="alert">{t('legal.failed')}</p>}
        {contacts.data && (
          <>
            <ul className="space-y-3">
              {contacts.data.organisations.map((listing) => (
                <ListingCard
                  key={listing.slug}
                  listing={listing}
                  first={listing === firstToCall(contacts.data.organisations)}
                />
              ))}
            </ul>
            <h3 className="text-lg font-semibold">{t('legal.lawyers')}</h3>
            {contacts.data.lawyers.length === 0 ? (
              <p className="text-muted">{t('legal.noLawyers')}</p>
            ) : (
              <>
                <p className="text-sm text-muted">{t('legal.lawyersNote')}</p>
                <ul className="space-y-3">
                  {contacts.data.lawyers.map((listing) => (
                    <ListingCard key={listing.slug} listing={listing} first={false} />
                  ))}
                </ul>
              </>
            )}
          </>
        )}
      </section>
    </div>
  )
}
