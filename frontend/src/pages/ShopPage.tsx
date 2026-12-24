import { useQuery } from '@tanstack/react-query'
import { ExternalLink, ShoppingBag } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Chip, ListStatus, Notice, PageHeader } from '../components/ui'
import { PLAIN } from '../components/styles'
import { CATEGORIES, loadShop, type ShopCategory } from '../data/shop'

/** Hand-picked products at partner stores. Clearly marked as affiliate links. */
export default function ShopPage() {
  const { t } = useTranslation()
  const [category, setCategory] = useState<ShopCategory | null>(null)
  const links = useQuery({ queryKey: ['shop'], queryFn: loadShop })
  const shown = (links.data ?? []).filter((link) => !category || link.category === category)

  return (
    <>
      <PageHeader icon={ShoppingBag} title={t('shop.heading')} intro={t('shop.intro')} />
      <Notice kind="info" className="mb-6">
        <p>{t('shop.disclosure')}</p>
      </Notice>
      <div
        className="-mx-4 mb-4 flex gap-2 overflow-x-auto px-4 pb-1"
        role="group"
        aria-label={t('shop.categories')}
      >
        {CATEGORIES.map((option) => (
          <Chip
            key={option}
            on={category === option}
            onClick={() => setCategory(category === option ? null : option)}
          >
            {t(`shop.category.${option}`)}
          </Chip>
        ))}
      </div>
      <ListStatus query={links} empty={t('shop.noneYet')} />
      <ul className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {shown.map((link) => (
          <li
            key={link.id}
            className="flex flex-col overflow-hidden rounded-2xl bg-surface ring-1 ring-hairline"
          >
            <div className="grid h-32 place-items-center" style={{ background: link.tone }}>
              <ShoppingBag aria-hidden size={40} className="text-ink opacity-25" />
            </div>
            <div className="flex flex-1 flex-col p-4">
              <h2 className="font-bold">{link.title}</h2>
              <p className="flex-1 text-sm text-muted">{link.why}</p>
              <p className="mt-2 font-semibold">{link.priceText}</p>
              <a
                href={link.url}
                target="_blank"
                rel="noreferrer sponsored"
                className={`${PLAIN} mt-3`}
              >
                {t('shop.buyAt', { partner: link.partner })} <ExternalLink aria-hidden size={16} />
              </a>
            </div>
          </li>
        ))}
      </ul>
    </>
  )
}
