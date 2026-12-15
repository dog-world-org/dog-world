import { Route, Routes } from 'react-router'
import RequireAuth from './auth/RequireAuth'
import Header from './components/Header'
import AccountPage from './pages/AccountPage'
import AdminPage from './pages/AdminPage'
import EmergencyPage from './pages/EmergencyPage'
import FaqPage from './pages/FaqPage'
import HomePage from './pages/HomePage'
import LegalPage from './pages/LegalPage'
import PrivacyPage from './pages/PrivacyPage'
import ProvidersPage from './pages/ProvidersPage'
import ResetPage from './pages/ResetPage'
import SignInPage from './pages/SignInPage'
import SignUpPage from './pages/SignUpPage'
import VerifyEmailPage from './pages/VerifyEmailPage'

export default function App() {
  return (
    <div className="min-h-screen bg-page text-ink">
      <Header />
      <main className="mx-auto max-w-3xl p-4">
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/emergency" element={<EmergencyPage />} />
          <Route path="/faq" element={<FaqPage />} />
          <Route path="/legal-help" element={<LegalPage />} />
          <Route path="/grooming" element={<ProvidersPage kind="grooming" />} />
          <Route path="/home-vet" element={<ProvidersPage kind="home-vet" />} />
          <Route path="/signup" element={<SignUpPage />} />
          <Route path="/signin" element={<SignInPage />} />
          <Route path="/verify-email" element={<VerifyEmailPage />} />
          <Route path="/reset" element={<ResetPage />} />
          <Route path="/privacy" element={<PrivacyPage />} />
          <Route
            path="/account"
            element={
              <RequireAuth>
                <AccountPage />
              </RequireAuth>
            }
          />
          <Route
            path="/admin"
            element={
              <RequireAuth roles={['OWNER', 'ADMIN']}>
                <AdminPage />
              </RequireAuth>
            }
          />
        </Routes>
      </main>
    </div>
  )
}
