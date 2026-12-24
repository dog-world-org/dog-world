/** Starts the offline helper in the built app (not in development, where files change all the time). */
export function startOfflineHelper() {
  if (!import.meta.env.PROD || !('serviceWorker' in navigator)) return
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('/sw.js').catch(() => {
      // The site works without it; only no-signal use is lost.
    })
  })
}
