import { CircleCheck, CircleX, TriangleExclamationPoint } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import type { Verdict } from '../../data/foods'

const LOOK = {
  SAFE: { box: 'bg-ok-soft text-ok-ink', icon: CircleCheck },
  CAUTION: { box: 'bg-warn-soft text-warn-ink', icon: TriangleExclamationPoint },
  TOXIC: { box: 'bg-danger-soft text-danger-ink', icon: CircleX },
}

/** Safe, Careful or Toxic: always an icon and a word, never colour alone. */
export default function VerdictBadge({
  verdict,
  large = false,
}: {
  verdict: Verdict
  large?: boolean
}) {
  const { t } = useTranslation()
  const { box, icon: Icon } = LOOK[verdict]
  return (
    <span
      className={`inline-flex shrink-0 items-center gap-1.5 rounded-full font-semibold ${box} ${
        large ? 'px-4 py-1.5 text-lg' : 'px-2.5 py-0.5 text-sm'
      }`}
    >
      <Icon aria-hidden size={large ? 22 : 16} /> {t(`food.verdict.${verdict}`)}
    </span>
  )
}
