import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { readReply } from '../api'
import FaqList, { type Faq } from './faq/FaqList'

const TOPICS = ['RESCUE', 'STERILISATION', 'FEEDING', 'NEIGHBOURS'] as const

/** Questions people ask about rescue, sterilisation, feeding and neighbours. Open to everyone. */
export default function FaqPage() {
  const { t } = useTranslation()
  const faq = useQuery({
    queryKey: ['faq'],
    queryFn: async () => readReply<Faq[]>(await fetch('/api/v1/faq')),
    retry: 1,
  })

  return (
    <div className="space-y-6">
      <h1 className="display text-4xl">{t('faq.heading')}</h1>
      <p>{t('faq.intro')}</p>
      <p className="rounded-2xl bg-warn-soft p-4 font-semibold text-warn-ink">
        ⚠ {t('faq.notice')}
      </p>
      <p>
        <Link to="/legal-help" className="underline">
          {t('faq.legalLink')}
        </Link>
      </p>
      {faq.isPending && <p role="status">{t('common.loading')}</p>}
      {faq.isError && <p role="alert">{t('faq.failed')}</p>}
      {faq.data &&
        TOPICS.map((topic) => {
          const items = faq.data.filter((item) => item.topic === topic)
          return (
            items.length > 0 && (
              <section key={topic} aria-labelledby={topic} className="space-y-3">
                <h2 id={topic} className="text-xl font-semibold">
                  {t(`faq.topics.${topic}`)}
                </h2>
                <FaqList items={items} />
              </section>
            )
          )
        })}
    </div>
  )
}
