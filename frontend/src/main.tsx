import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'
import App from './App'
import AuthProvider from './auth/AuthProvider'
import './i18n'
import './index.css'
import { startOfflineHelper } from './offline/register'

// Try the network even when the phone says it is offline: the offline helper answers from its kept copy.
const queryClient = new QueryClient({
  defaultOptions: { queries: { networkMode: 'offlineFirst' } },
})

startOfflineHelper()

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <BrowserRouter>
          <App />
        </BrowserRouter>
      </AuthProvider>
    </QueryClientProvider>
  </StrictMode>,
)
