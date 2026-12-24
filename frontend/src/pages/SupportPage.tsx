import { useQuery } from '@tanstack/react-query'
import { ExternalLink, Globe, HandHeart, Phone } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { CheckedBadge, ListStatus, Notice, PageHeader } from '../components/ui'
import { ACCENT, dial, PLAIN } from '../components/styles'
import { loadNgos } from '../data/support'

/** Give directly to organisations that help dogs. Dog World handles no money. */
export default function SupportPage() {
  const { t } = useTranslation()
  const ngos = useQuery({ queryKey: ['ngos'], queryFn: loadNgos })

  return (
    <>
      <PageHeader icon={HandHeart} title={t('support.heading')} intro={t('support.intro')} />
      <Notice kind="info" className="mb-6">
        <p className="font-semibold">{t('support.noMoney')}</p>
        <p>{t('support.indianDonors')}</p>
      </Notice>
      <ListStatus query={ngos} empty={t('support.noneYet')} />
      <ul className="grid gap-4 md:grid-cols-2">
        {ngos.data?.map((ngo, index) => (
          <li
            key={ngo.slug}
            className="flex flex-col rounded-2xl bg-surface p-5 ring-1 ring-hairline"
          >
            <div className="mb-1">
              <CheckedBadge checked={ngo.verified} />
            </div>
            <h2 className="text-xl font-bold">{ngo.name}</h2>
            <p className="text-muted">{ngo.area}</p>
            <ul className="my-3 flex flex-wrap gap-1.5">
              {ngo.does.map((work) => (
                <li
                  key={work}
                  className="rounded-full bg-primary-soft px-2.5 py-0.5 text-sm font-medium text-primary-ink"
                >
                  {work}
                </li>
              ))}
            </ul>
            <p className="flex-1">{ngo.about}</p>
            <div className="mt-4 flex flex-wrap gap-2">
              {ngo.donateUrl ? (
                // Only the first card's button is marigold: one main action per page.
                <a
                  href={ngo.donateUrl}
                  target="_blank"
                  rel="noreferrer"
                  className={index === 0 ? ACCENT : PLAIN}
                >
                  {t('support.donate')} <ExternalLink aria-hidden size={16} />
                </a>
              ) : (
                <>
                  <p className="basis-full text-sm text-muted">{t('support.askHow')}</p>
                  {ngo.phones[0] && (
                    <a href={`tel:${dial(ngo.phones[0])}`} className={PLAIN}>
                      <Phone aria-hidden size={16} />{' '}
                      {t('emergency.call', { number: ngo.phones[0] })}
                    </a>
                  )}
                  {ngo.website && (
                    <a href={ngo.website} target="_blank" rel="noreferrer" className={PLAIN}>
                      <Globe aria-hidden size={16} /> {t('support.visit')}
                    </a>
                  )}
                </>
              )}
            </div>
          </li>
        ))}
      </ul>
    </>
  )
}
