import { useQuery } from '@tanstack/react-query'
import { Ban, CircleCheck, Clock, Phone } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, useParams } from 'react-router'
import { LoadFailed, Notice, ReviewFooter } from '../components/ui'
import { loadGuide } from '../data/firstAid'
import NotFoundPage from './NotFoundPage'
import ReportProblem from '../components/ReportProblem'
import SaveButton from '../components/SaveButton'

/** One first aid guide: red flags first, then the steps in order, then what not to do. */
export default function FirstAidArticlePage() {
  const { t } = useTranslation()
  const { slug = '' } = useParams()
  const guide = useQuery({ queryKey: ['guide', slug], queryFn: () => loadGuide(slug) })

  if (guide.isPending) return <p role="status">{t('common.loading')}</p>
  if (guide.isError) return <LoadFailed onRetry={() => guide.refetch()} />
  if (!guide.data) return <NotFoundPage />
  const item = guide.data

  return (
    <article className="mx-auto max-w-2xl">
      <Link to="/first-aid" className="mb-2 inline-flex min-h-11 items-center text-primary">
        {t('firstAid.back')}
      </Link>
      <h1 className="display text-4xl">{item.title}</h1>
      <p className="mt-2 text-lg text-muted">{item.summary}</p>
      <div className="mt-3 mb-6">
        <SaveButton item={{ type: 'FIRST_AID', slug: item.slug, title: item.title }} />
      </div>

      <Notice kind="danger" className="mb-8">
        <p className="font-semibold">{t('firstAid.redFlags')}</p>
        <ul className="list-disc pl-5">
          {item.redFlags.map((flag) => (
            <li key={flag}>{flag}</li>
          ))}
        </ul>
      </Notice>

      <section aria-labelledby="steps" className="mb-8">
        <h2 id="steps" className="mb-4 flex items-center gap-2 text-2xl font-bold">
          <CircleCheck aria-hidden className="text-primary" /> {t('firstAid.steps')}
        </h2>
        <ol className="space-y-4">
          {item.steps.map((step, index) => (
            <li key={step} className="flex gap-4">
              <span className="grid size-9 shrink-0 place-items-center rounded-full bg-primary font-bold text-on-primary">
                {index + 1}
              </span>
              <p className="pt-1 text-lg">{step}</p>
            </li>
          ))}
        </ol>
      </section>

      <section
        aria-labelledby="donts"
        className="mb-8 rounded-2xl bg-surface p-5 ring-1 ring-hairline"
      >
        <h2 id="donts" className="mb-3 flex items-center gap-2 text-xl font-bold">
          <Ban aria-hidden className="text-danger" /> {t('firstAid.donts')}
        </h2>
        <ul className="space-y-2">
          {item.donts.map((dont) => (
            <li key={dont}>{dont}</li>
          ))}
        </ul>
      </section>

      <section aria-labelledby="wait" className="mb-8">
        <h2 id="wait" className="mb-2 flex items-center gap-2 text-xl font-bold">
          <Clock aria-hidden className="text-primary" /> {t('firstAid.canWait')}
        </h2>
        <p>{item.canWait}</p>
      </section>

      <ReviewFooter
        reviewer={item.reviewer}
        inReview={item.inReview}
        sources={item.sources}
        lastReviewed={item.lastReviewed}
      />
      <p className="mt-2 text-sm text-muted">{t('firstAid.disclaimer')}</p>
      <div className="mt-2 text-sm">
        <ReportProblem target="ARTICLE" label={`${item.title} (${item.slug})`} />
      </div>

      {/* On a phone the way to a vet stays in reach of the thumb. */}
      <div className="no-print fixed inset-x-0 bottom-[calc(3.5rem+env(safe-area-inset-bottom))] z-20 border-t border-hairline bg-surface p-2 sm:hidden">
        <Link
          to="/emergency"
          className="flex min-h-12 items-center justify-center gap-2 rounded-xl bg-danger font-semibold text-on-danger"
        >
          <Phone aria-hidden size={20} /> {t('firstAid.callVet')}
        </Link>
      </div>
    </article>
  )
}
