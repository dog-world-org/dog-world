import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, type ReactNode } from 'react'
import * as session from './session'
import { AuthContext, type User } from './useAuth'

const ME = ['me']

/** Uses the refresh cookie, if there is one, to sign in again without asking. */
async function restore(): Promise<User | null> {
  if ((await session.refresh()) !== 'ok') return null
  return session.authFetch<User>('/api/v1/me').catch(() => null)
}

export default function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const { data: user = null, isPending: loading } = useQuery({
    queryKey: ME,
    queryFn: restore,
    staleTime: Infinity,
    gcTime: Infinity,
  })

  useEffect(
    () =>
      session.onSessionChange((event) => {
        // Never show one person's data to the next.
        queryClient.removeQueries({ predicate: (query) => query.queryKey[0] !== ME[0] })
        if (event === 'signedOut') queryClient.setQueryData(ME, null)
        else void queryClient.invalidateQueries({ queryKey: ME })
      }),
    [queryClient],
  )

  async function reloadUser() {
    queryClient.setQueryData(ME, await session.authFetch<User>('/api/v1/me'))
  }

  async function signIn(email: string, password: string, rememberMe: boolean) {
    await session.signIn(email, password, rememberMe)
    queryClient.removeQueries({ predicate: (query) => query.queryKey[0] !== ME[0] })
    await reloadUser()
  }

  return (
    <AuthContext.Provider value={{ user, loading, signIn, reloadUser }}>
      {children}
    </AuthContext.Provider>
  )
}
