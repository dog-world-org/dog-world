import { useTranslation } from 'react-i18next'

export type Faq = {
  slug: string
  topic: string | null
  question: string
  answer: string[]
  lastReviewed: string
  reviewedBy: string | null
  reviewedAt: string | null
  vetReviewPending: boolean
  sources: { url: string; title: string | null; date: string | null }[]
}

const external = (url: string) => !url.startsWith('/')

/** Questions that open to their answer, sources, date checked and review state. */
export default function FaqList({ items }: { items: Faq[] }) {
  const { t } = useTranslation()

  return (
    <>
      {items.map((item) => (
        <details key={item.slug} className="rounded-2xl bg-surface p-4 ring-1 ring-hairline">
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
            {item.vetReviewPending && (
              <p className="rounded-lg bg-warn-soft p-2 text-sm text-warn-ink">
                ⚠ {t('faq.vetPending')}
              </p>
            )}
            {item.sources.length > 0 && (
              <p className="text-sm">
                {t('legal.sources')}:{' '}
                {item.sources.map((source, index) => (
                  <span key={source.url}>
                    {index > 0 && '; '}
                    <a
                      href={source.url}
                      className="underline"
                      {...(external(source.url) ? { target: '_blank', rel: 'noreferrer' } : {})}
                    >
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
    </>
  )
}
