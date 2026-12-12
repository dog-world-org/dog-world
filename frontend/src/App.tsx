import { Route, Routes } from 'react-router'
import Header from './components/Header'
import EmergencyPage from './pages/EmergencyPage'
import HomePage from './pages/HomePage'

export default function App() {
  return (
    <div className="min-h-screen bg-white text-gray-900">
      <Header />
      <main className="mx-auto max-w-3xl p-4">
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/emergency" element={<EmergencyPage />} />
        </Routes>
      </main>
    </div>
  )
}
