/** The Dog World mark: the head of an Indian street dog (an Indie), ears up, drawn in one colour. */
export default function Logo({ size = 36 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 48 48" aria-hidden className="shrink-0">
      <rect width="48" height="48" rx="14" className="fill-primary" />
      <path
        className="fill-on-primary"
        d="M13 9.5c.6-.4 1.4-.3 1.9.2l6.3 6.8h5.6l6.3-6.8c.5-.5 1.3-.6 1.9-.2.5.3.8 1 .7 1.6l-1.6 11.2c1.4 1.9 2.2 4.2 2.2 6.7 0 6-4.9 10.5-12.3 10.5S11.7 35 11.7 29c0-2.5.8-4.8 2.2-6.7L12.3 11.1c-.1-.6.2-1.3.7-1.6Z"
      />
      <circle cx="19.5" cy="26" r="2" className="fill-primary" />
      <circle cx="28.5" cy="26" r="2" className="fill-primary" />
      <path
        className="fill-primary"
        d="M21 32.2c0-1 1.3-1.7 3-1.7s3 .7 3 1.7-1.3 2.3-3 2.3-3-1.3-3-2.3Z"
      />
    </svg>
  )
}

/** The same dog head on its own, in the current text colour, for picture areas without a photo. */
export function DogHead({ className = '' }: { className?: string }) {
  return (
    <svg viewBox="10 8 28 32" aria-hidden className={className}>
      <path
        fill="currentColor"
        d="M13 9.5c.6-.4 1.4-.3 1.9.2l6.3 6.8h5.6l6.3-6.8c.5-.5 1.3-.6 1.9-.2.5.3.8 1 .7 1.6l-1.6 11.2c1.4 1.9 2.2 4.2 2.2 6.7 0 6-4.9 10.5-12.3 10.5S11.7 35 11.7 29c0-2.5.8-4.8 2.2-6.7L12.3 11.1c-.1-.6.2-1.3.7-1.6Z"
      />
    </svg>
  )
}
