import { lazy, Suspense, type ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { Route, Routes, useLocation } from 'react-router'
import RequireAuth from './auth/RequireAuth'
import BottomBar from './components/BottomBar'
import ErrorBoundary from './components/ErrorBoundary'
import Footer from './components/Footer'
import Header from './components/Header'
import OfflineNotice from './components/OfflineNotice'
import PageTitle from './components/PageTitle'
import EmergencyPage from './pages/EmergencyPage'
import HomePage from './pages/HomePage'
import NotFoundPage from './pages/NotFoundPage'
import ResetPage from './pages/ResetPage'
import SignInPage from './pages/SignInPage'
import SignUpPage from './pages/SignUpPage'
import VerifyEmailPage from './pages/VerifyEmailPage'

// Home, Emergency and sign-in come with the first download. Every other page loads when it is
// opened, so a slow phone gets to the Emergency button sooner.
const AccountPage = lazy(() => import('./pages/AccountPage'))
const AdminPage = lazy(() => import('./pages/AdminPage'))
const BreedPage = lazy(() => import('./pages/BreedPage'))
const BreedsPage = lazy(() => import('./pages/BreedsPage'))
const DirectoryEntryPage = lazy(() => import('./pages/DirectoryEntryPage'))
const DirectoryPage = lazy(() => import('./pages/DirectoryPage'))
const DogCardPage = lazy(() => import('./pages/DogCardPage'))
const DogPage = lazy(() => import('./pages/DogPage'))
const FaqPage = lazy(() => import('./pages/FaqPage'))
const FeedingSpotsPage = lazy(() => import('./pages/FeedingSpotsPage'))
const FirstAidArticlePage = lazy(() => import('./pages/FirstAidArticlePage'))
const FirstAidPage = lazy(() => import('./pages/FirstAidPage'))
const FoodCheckerPage = lazy(() => import('./pages/FoodCheckerPage'))
const LegalPage = lazy(() => import('./pages/LegalPage'))
const MyDogsPage = lazy(() => import('./pages/MyDogsPage'))
const PrivacyPage = lazy(() => import('./pages/PrivacyPage'))
const ProvidersPage = lazy(() => import('./pages/ProvidersPage'))
const SearchPage = lazy(() => import('./pages/SearchPage'))
const ShopPage = lazy(() => import('./pages/ShopPage'))
const StaticPage = lazy(() => import('./pages/StaticPage'))
const StreetDogsPage = lazy(() => import('./pages/StreetDogsPage'))
const SupportPage = lazy(() => import('./pages/SupportPage'))

const signedIn = (page: ReactNode) => <RequireAuth>{page}</RequireAuth>

export default function App() {
  const { t } = useTranslation()
  const { pathname } = useLocation()
  return (
    <div className="flex min-h-screen flex-col bg-page text-ink">
      <a
        href="#main"
        className="sr-only focus:not-sr-only focus:absolute focus:top-2 focus:left-2 focus:z-50 focus:rounded-lg focus:bg-surface focus:p-3"
      >
        {t('common.skip')}
      </a>
      <Header />
      <OfflineNotice />
      <PageTitle />
      <main
        id="main"
        // At least a screen tall, so the footer never starts in view and jumps down as content loads.
        className="mx-auto min-h-svh w-full max-w-6xl flex-1 px-4 pt-6 pb-bar sm:pb-10"
      >
        <ErrorBoundary resetKey={pathname}>
          <Suspense fallback={<p role="status">{t('common.loading')}</p>}>
            <Routes>
              <Route path="/" element={<HomePage />} />
              <Route path="/emergency" element={<EmergencyPage />} />
              <Route path="/first-aid" element={<FirstAidPage />} />
              <Route path="/first-aid/:slug" element={<FirstAidArticlePage />} />
              <Route path="/is-it-safe" element={<FoodCheckerPage />} />
              <Route path="/breeds" element={<BreedsPage />} />
              <Route path="/breeds/:slug" element={<BreedPage />} />
              <Route path="/directory" element={<DirectoryPage />} />
              <Route path="/directory/:slug" element={<DirectoryEntryPage />} />
              <Route path="/street-dogs" element={<StreetDogsPage />} />
              <Route path="/street-dogs/feeding-spots" element={<FeedingSpotsPage />} />
              <Route path="/support" element={<SupportPage />} />
              <Route path="/shop" element={<ShopPage />} />
              <Route path="/search" element={<SearchPage />} />
              <Route path="/faq" element={<FaqPage />} />
              <Route path="/legal-help" element={<LegalPage />} />
              <Route path="/grooming" element={<ProvidersPage kind="grooming" />} />
              <Route path="/home-vet" element={<ProvidersPage kind="home-vet" />} />
              <Route path="/signup" element={<SignUpPage />} />
              <Route path="/signin" element={<SignInPage />} />
              <Route path="/verify-email" element={<VerifyEmailPage />} />
              <Route path="/reset" element={<ResetPage />} />
              <Route path="/privacy" element={<PrivacyPage />} />
              {(['about', 'contact', 'grievance', 'terms', 'disclaimer'] as const).map((page) => (
                <Route key={page} path={`/${page}`} element={<StaticPage page={page} />} />
              ))}
              <Route path="/account" element={signedIn(<AccountPage />)} />
              <Route path="/account/dogs" element={signedIn(<MyDogsPage />)} />
              <Route path="/account/dogs/:id" element={signedIn(<DogPage />)} />
              <Route path="/account/dogs/:id/card" element={signedIn(<DogCardPage />)} />
              <Route
                path="/admin"
                element={
                  <RequireAuth roles={['OWNER', 'ADMIN']}>
                    <AdminPage />
                  </RequireAuth>
                }
              />
              <Route path="*" element={<NotFoundPage />} />
            </Routes>
          </Suspense>
        </ErrorBoundary>
      </main>
      <Footer />
      <BottomBar />
    </div>
  )
}
