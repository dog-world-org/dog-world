import { useQuery } from '@tanstack/react-query'
import { ChevronRight, HeartPulse } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { LoadFailed, Notice, PageHeader } from '../components/ui'
import { findGuides, loadGuides, type GuideSummary } from '../data/firstAid'

/** First aid guides: search by what you see, the urgent five first. */
export default function FirstAidPage() {
  const { t } = useTranslation()
  const [words, setWords] = useState('')
  const guides = useQuery({ queryKey: ['guides'], queryFn: loadGuides })
  const found = guides.data ? findGuides(guides.data, words) : []

  return (
    <>
      <PageHeader icon={HeartPulse} title={t('firstAid.heading')} intro={t('firstAid.intro')} />
      <Notice kind="danger" className="mb-6">
        <p className="font-semibold">{t('firstAid.goNow')}</p>
        <ul className="list-disc pl-5">
          {(['breathing', 'bleeding', 'collapse', 'poison', 'fits'] as const).map((sign) => (
            <li key={sign}>{t(`firstAid.goNowSigns.${sign}`)}</li>
          ))}
        </ul>
        <Link to="/emergency" className="inline-flex min-h-11 items-center font-semibold underline">
          {t('firstAid.findVet')}
        </Link>
      </Notice>

      <label htmlFor="symptom" className="mb-1 block font-semibold">
        {t('firstAid.searchLabel')}
      </label>
      <input
        id="symptom"
        type="search"
        value={words}
        onChange={(event) => setWords(event.target.value)}
        placeholder={t('firstAid.placeholder')}
        className="mb-6 min-h-12 w-full rounded-xl border border-line bg-surface px-4 text-lg"
      />

      {guides.isPending && <p role="status">{t('common.loading')}</p>}
      {guides.isError && <LoadFailed onRetry={() => guides.refetch()} />}
      {guides.data?.length === 0 && (
        <Notice kind="info" className="mb-6">
          <p>{t('firstAid.noneYet')}</p>
        </Notice>
      )}
      {!guides.data?.length ? null : words.trim() ? (
        <GuideList guides={found} empty={t('firstAid.noMatch')} />
      ) : (
        <div className="space-y-8">
          <section aria-labelledby="urgent">
            <h2 id="urgent" className="mb-3 text-xl font-bold">
              {t('firstAid.urgent')}
            </h2>
            <GuideList guides={found.filter((guide) => guide.urgent)} />
          </section>
          <section aria-labelledby="common">
            <h2 id="common" className="mb-3 text-xl font-bold">
              {t('firstAid.common')}
            </h2>
            <GuideList guides={found.filter((guide) => !guide.urgent)} />
          </section>
        </div>
      )}
    </>
  )
}

function GuideList({ guides, empty }: { guides: GuideSummary[]; empty?: string }) {
  const { t } = useTranslation()
  if (guides.length === 0) return <p className="text-muted">{empty}</p>
  return (
    <ul className="grid gap-3 sm:grid-cols-2">
      {guides.map((guide) => (
        <li key={guide.slug}>
          <Link
            to={`/first-aid/${guide.slug}`}
            className="flex h-full items-center gap-3 rounded-2xl border border-hairline bg-surface p-4 hover:border-primary"
          >
            <span className="flex-1">
              <span className="block text-lg font-semibold">{guide.title}</span>
              <span className="block text-muted">{guide.summary}</span>
              {guide.inReview && (
                <span className="mt-1 inline-block rounded-full bg-warn-soft px-2 py-0.5 text-xs font-semibold text-warn-ink">
                  {t('review.inReviewShort')}
                </span>
              )}
            </span>
            <ChevronRight aria-hidden className="shrink-0 text-muted" />
          </Link>
        </li>
      ))}
    </ul>
  )
}
