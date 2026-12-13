import { createContext, useContext } from 'react'

export type User = {
  id: number
  email: string
  displayName: string
  role: 'OWNER' | 'ADMIN' | 'USER'
  emailVerified: boolean
}

export type Auth = {
  user: User | null
  /** True until we know whether the browser is signed in. */
  loading: boolean
  signIn: (email: string, password: string, rememberMe: boolean) => Promise<void>
  reloadUser: () => Promise<void>
}

export const AuthContext = createContext<Auth | null>(null)

export function useAuth(): Auth {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error('useAuth needs an AuthProvider')
  return auth
}
