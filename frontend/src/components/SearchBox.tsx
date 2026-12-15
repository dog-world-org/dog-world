import { Search } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router'

/** Sends the words to the search page. `compact` is the small one in the header. */
export default function SearchBox({
  compact = false,
  start = '',
}: {
  compact?: boolean
  start?: string
}) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [words, setWords] = useState(start)

  return (
    <form
      role="search"
      onSubmit={(event) => {
        event.preventDefault()
        if (words.trim()) navigate(`/search?q=${encodeURIComponent(words.trim())}`)
      }}
      className="relative"
    >
      <Search
        aria-hidden
        size={compact ? 18 : 22}
        className="pointer-events-none absolute top-1/2 left-3 -translate-y-1/2 text-muted"
      />
      <input
        type="search"
        value={words}
        onChange={(event) => setWords(event.target.value)}
        aria-label={t('search.label')}
        placeholder={t(compact ? 'search.short' : 'search.placeholder')}
        className={`w-full rounded-xl border border-line bg-surface text-ink placeholder:text-muted ${
          compact ? 'min-h-11 pr-3 pl-9' : 'min-h-14 pr-4 pl-11 text-lg'
        }`}
      />
    </form>
  )
}
