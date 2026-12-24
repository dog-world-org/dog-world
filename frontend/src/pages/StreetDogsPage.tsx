import { useQuery } from '@tanstack/react-query'
import { BookOpen, MapPinned, Phone } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { ListStatus, Notice, PageHeader } from '../components/ui'
import { PRIMARY, PLAIN } from '../components/styles'
import { loadLawGuide } from '../data/streetDogs'

/** The law and feeder guide: one page, each part a short list people can read on a phone. */
export default function StreetDogsPage() {
  const { t } = useTranslation()
  const guide = useQuery({ queryKey: ['law-guide'], queryFn: loadLawGuide })

  return (
    <>
      <PageHeader icon={BookOpen} title={t('street.heading')} intro={t('street.intro')} />
      <Notice kind="warn" className="mb-6">
        <p>{t('street.notice')}</p>
      </Notice>
      <div className="mb-8 flex flex-wrap gap-2">
        <Link to="/street-dogs/feeding-spots" className={PRIMARY}>
          <MapPinned aria-hidden size={18} /> {t('street.spots')}
        </Link>
        <a href="tel:1533" className={PLAIN}>
          <Phone aria-hidden size={18} /> {t('street.call1533')}
        </a>
        <Link to="/legal-help" className={PLAIN}>
          {t('street.legal')}
        </Link>
      </div>

      <ListStatus query={guide} />
      <nav aria-label={t('street.contents')} className="mb-8">
        <ul className="-mx-4 flex gap-2 overflow-x-auto px-4">
          {guide.data?.map((part) => (
            <li key={part.id} className="shrink-0">
              <a
                href={`#${part.id}`}
                className="inline-flex min-h-11 items-center rounded-full bg-primary-soft px-4 font-medium text-primary-ink"
              >
                {part.title}
              </a>
            </li>
          ))}
        </ul>
      </nav>

      <div className="space-y-10">
        {guide.data?.map((part) => (
          <section
            key={part.id}
            id={part.id}
            aria-labelledby={`${part.id}-h`}
            className="scroll-mt-24"
          >
            <h2 id={`${part.id}-h`} className="display mb-3 text-3xl">
              {part.title}
            </h2>
            <ul className="max-w-prose space-y-3 text-lg">
              {part.points.map((point) => (
                <li key={point} className="border-l-4 border-primary-soft pl-4">
                  {point}
                </li>
              ))}
            </ul>
            {part.sources.length > 0 && (
              <p className="mt-3 text-sm text-muted">
                {t('legal.sources')}:{' '}
                {part.sources.map((source) => (
                  <a
                    key={source.url}
                    href={source.url}
                    target="_blank"
                    rel="noreferrer"
                    className="underline"
                  >
                    {source.title}
                  </a>
                ))}
              </p>
            )}
          </section>
        ))}
      </div>
      <p className="mt-10 text-sm text-muted">{t('legal.reviewPending')}</p>
    </>
  )
}
