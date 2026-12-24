import { Component, type ErrorInfo, type ReactNode } from 'react'
import { Translation } from 'react-i18next'

type Props = { children: ReactNode; resetKey?: string }
type State = { failed: boolean; resetKey?: string }

/**
 * If a page breaks while drawing, show a calm message with a way back instead of a blank screen.
 * The header with the Emergency button stays outside, so it keeps working. Moving to another page
 * (a new resetKey) clears the error.
 */
export default class ErrorBoundary extends Component<Props, State> {
  state: State = { failed: false, resetKey: this.props.resetKey }

  static getDerivedStateFromError(): Partial<State> {
    return { failed: true }
  }

  static getDerivedStateFromProps(props: Props, state: State): Partial<State> | null {
    return props.resetKey !== state.resetKey ? { failed: false, resetKey: props.resetKey } : null
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    // No personal data is in these: they describe the code, not the person.
    console.error('Page failed', error.message, info.componentStack)
  }

  render() {
    if (!this.state.failed) return this.props.children
    return (
      <Translation>
        {(t) => (
          <section role="alert" className="mx-auto max-w-xl py-8 text-center">
            <h1 className="display text-3xl">{t('errors.pageHeading')}</h1>
            <p className="mt-3 text-lg text-muted">{t('errors.pageText')}</p>
            <div className="mt-6 flex flex-col gap-3 sm:flex-row sm:justify-center">
              <a
                href="/emergency"
                className="inline-flex min-h-12 items-center justify-center rounded-xl bg-danger px-5 font-semibold text-on-danger"
              >
                {t('notFound.emergency')}
              </a>
              <button
                type="button"
                onClick={() => window.location.reload()}
                className="inline-flex min-h-12 items-center justify-center rounded-xl bg-primary px-5 font-semibold text-on-primary"
              >
                {t('errors.reload')}
              </button>
            </div>
          </section>
        )}
      </Translation>
    )
  }
}
