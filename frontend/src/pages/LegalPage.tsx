import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { readReply } from '../api'
import FaqList, { type Faq } from './faq/FaqList'
import ListingCard, { type Listing } from './listings/ListingCard'

type Contacts = { city: string; organisations: Listing[]; lawyers: Listing[] }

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
        {t('legal.moreQuestions')}{' '}
        <Link to="/faq" className="underline">
          {t('legal.moreQuestionsLink')}
        </Link>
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
        {faq.data && <FaqList items={faq.data} />}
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
                <ListingCard key={listing.slug} listing={listing} first={listing.primary} />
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
