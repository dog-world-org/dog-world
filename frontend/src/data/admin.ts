/**
 * Admin panel sample data (UI-first). Users come from GET /api/v1/admin/users once the page is
 * wired; content counts and suggestions need the next migrations (PENDING 3, 10, 12).
 */
export type AdminUser = {
  id: number
  displayName: string
  email: string
  role: 'OWNER' | 'ADMIN' | 'USER'
  status: 'ACTIVE' | 'DISABLED'
  joined: string
}

export type Suggestion = {
  id: number
  target: string
  targetType: 'place' | 'article' | 'food' | 'breed'
  message: string
  from: string
  at: string
}

export const ADMIN_USERS: AdminUser[] = [
  {
    id: 1,
    displayName: 'Rishi',
    email: 'owner@example.org',
    role: 'OWNER',
    status: 'ACTIVE',
    joined: '2026-12-13',
  },
  {
    id: 2,
    displayName: 'Sample admin',
    email: 'admin@example.org',
    role: 'ADMIN',
    status: 'ACTIVE',
    joined: '2026-12-14',
  },
  {
    id: 3,
    displayName: 'Asha',
    email: 'asha@example.org',
    role: 'USER',
    status: 'ACTIVE',
    joined: '2026-12-15',
  },
  {
    id: 4,
    displayName: 'Ravi',
    email: 'ravi@example.org',
    role: 'USER',
    status: 'DISABLED',
    joined: '2026-12-15',
  },
]

export const SUGGESTIONS: Suggestion[] = [
  {
    id: 1,
    target: 'Cessna Lifeline Veterinary Hospital',
    targetType: 'place',
    message: 'Their second number is not working any more.',
    from: 'Asha',
    at: '2026-12-15T09:12:00Z',
  },
  {
    id: 2,
    target: 'Is it safe? Jackfruit',
    targetType: 'food',
    message: 'Please add a note about the seeds being a choking risk.',
    from: 'Ravi',
    at: '2026-12-14T17:40:00Z',
  },
  {
    id: 3,
    target: 'Heatstroke',
    targetType: 'article',
    message: 'Could you add a picture of where to pour the water?',
    from: 'Asha',
    at: '2026-12-13T06:05:00Z',
  },
]

/** What an OWNER or ADMIN may do to another account. The server decides again on every call (AccessPolicy). */
export function allowedActions(me: AdminUser['role'], them: AdminUser) {
  const touchable = me === 'OWNER' ? them.role !== 'OWNER' : me === 'ADMIN' && them.role === 'USER'
  return {
    disable: touchable,
    remove: touchable,
    changeRole: me === 'OWNER' && them.role !== 'OWNER',
  }
}
