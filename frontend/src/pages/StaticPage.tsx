import { useTranslation } from 'react-i18next'
import { Notice, PageHeader } from '../components/ui'

/** About, contact, grievance officer, terms and disclaimer. The legal texts are drafts (PENDING 19). */
export default function StaticPage({
  page,
}: {
  page: 'about' | 'contact' | 'grievance' | 'terms' | 'disclaimer'
}) {
  const { t } = useTranslation()
  const paragraphs = t(`static.${page}.body`, { returnObjects: true }) as string[]
  return (
    <div className="max-w-prose">
      <PageHeader title={t(`static.${page}.heading`)} />
      {page !== 'about' && (
        <Notice kind="warn" className="mb-6">
          <p>{t('static.draft')}</p>
        </Notice>
      )}
      <div className="space-y-4 text-lg">
        {paragraphs.map((paragraph) => (
          <p key={paragraph}>{paragraph}</p>
        ))}
      </div>
    </div>
  )
}
