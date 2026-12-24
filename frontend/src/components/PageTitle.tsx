import { useEffect, useRef } from 'react'
import { useLocation } from 'react-router'

const SITE = 'Dog World'

/**
 * Keeps the browser title in step with the page's main heading ("Emergency | Dog World"), and after
 * moving to another page puts the focus on that heading, so a screen reader says where the person is
 * now. Pages load their content after a moment, so it watches the page until the heading is there.
 */
export default function PageTitle() {
  const { pathname } = useLocation()
  const first = useRef(true)

  useEffect(() => {
    const main = document.getElementById('main')
    if (!main) return
    const moved = !first.current
    first.current = false
    let focused = false

    const update = () => {
      const heading = main.querySelector('h1')
      const text = heading?.textContent?.trim()
      document.title = text && text !== SITE ? `${text} | ${SITE}` : SITE
      if (heading && moved && !focused) {
        focused = true
        heading.setAttribute('tabindex', '-1')
        heading.focus({ preventScroll: true })
      }
    }
    update()
    const watcher = new MutationObserver(update)
    watcher.observe(main, { childList: true, subtree: true, characterData: true })
    return () => watcher.disconnect()
  }, [pathname])

  return null
}
