import { ApiError } from '../api'
import { authFetch, authRequest } from '../auth/session'
import { shrinkPhoto } from './photos'

/**
 * The admin panel's calls, all under /api/v1/admin. Only OWNER and ADMIN get answers; the server
 * checks every call again (AccessPolicy), the page only hides buttons.
 */
export type Role = 'OWNER' | 'ADMIN' | 'USER'

export type Page<T> = { items: T[]; page: number; size: number; total: number }

export type Dashboard = {
  uncheckedPlaces: number
  openSuggestions: number
  firstAidWaitingForVet: number
  users: number
}

export type AdminUser = {
  id: number
  /** null when an ADMIN looks at an OWNER: the server hides it. */
  email: string | null
  displayName: string
  role: Role
  status: 'ACTIVE' | 'DISABLED' | 'DELETED'
  emailVerified: boolean
}

export type PlaceRow = {
  id: number
  type: string
  slug: string
  name: string
  area: string | null
  city: string | null
  status: string
  verified: boolean
  verifiedAt: string | null
  updatedAt: string
}

export type ContentKind = 'articles' | 'foods' | 'breeds'
export type ContentStatus = 'DRAFT' | 'IN_REVIEW' | 'PUBLISHED' | 'ARCHIVED'

export type ContentRow = {
  id: number
  kind: string
  slug: string
  title: string
  status: ContentStatus
  vetReviewPending: boolean
  updatedAt: string
}

export type Suggestion = {
  suggestion: {
    id: number
    targetType: string
    targetId: number | null
    targetLabel: string | null
    message: string
    status: 'OPEN' | 'ACCEPTED' | 'REJECTED'
    createdAt: string
  }
  from: string
}

export type TechnicalSetting = {
  key: string
  value: string
  encrypted: boolean
  description: string | null
}

export type Revision = {
  version: number
  editorId: number | null
  savedAt: string
  snapshot: Record<string, unknown>
}

/** Newest first. `kind` is places, articles, foods, breeds or shop-links. */
export const loadRevisions = (kind: string, id: number) =>
  authFetch<Revision[]>(`/api/v1/admin/${kind}/${id}/revisions`)

/** The top-level fields (of the saved form) that differ from the version before. */
export function changedFields(newer: Revision, older: Revision | undefined): string[] {
  const form = (revision: Revision) =>
    (revision.snapshot.form ?? revision.snapshot) as Record<string, unknown>
  const now: Record<string, unknown> = { status: newer.snapshot.status, ...form(newer) }
  if (!older) return []
  const before: Record<string, unknown> = { status: older.snapshot.status, ...form(older) }
  return Object.keys({ ...now, ...before }).filter(
    (key) => JSON.stringify(now[key]) !== JSON.stringify(before[key]),
  )
}

export type CheckMethod = 'PHONE' | 'VISIT' | 'EMAIL' | 'OFFICIAL_LIST' | 'WEBSITE'

export const loadDashboard = () => authFetch<Dashboard>('/api/v1/admin/dashboard')

export const loadUsers = () => authFetch<Page<AdminUser>>('/api/v1/admin/users?size=100')
export const setEnabled = (id: number, enabled: boolean) =>
  authFetch<void>(`/api/v1/admin/users/${id}/enabled`, 'PUT', { enabled })
export const changeRole = (id: number, role: Role) =>
  authFetch<void>(`/api/v1/admin/users/${id}/role`, 'PUT', { role })
export const deleteUser = (id: number) => authFetch<void>(`/api/v1/admin/users/${id}`, 'DELETE')

export const loadAdminPlaces = (uncheckedOnly: boolean, words: string) =>
  authFetch<Page<PlaceRow>>(
    `/api/v1/admin/places?size=100&unchecked=${uncheckedOnly}&q=${encodeURIComponent(words)}`,
  )
export const markChecked = (id: number, checkedBy: string, method: CheckMethod) =>
  authFetch<unknown>(`/api/v1/admin/places/${id}/check`, 'POST', { checkedBy, method })
export const changePlaceStatus = (id: number, status: 'PUBLISHED' | 'DRAFT' | 'ARCHIVED') =>
  authFetch<unknown>(`/api/v1/admin/places/${id}/status`, 'PUT', { status })
export const markUnchecked = (id: number) =>
  authFetch<unknown>(`/api/v1/admin/places/${id}/check`, 'DELETE')

export type ShopRow = {
  id: number
  title: string
  category: string
  partner: string
  status: 'DRAFT' | 'PUBLISHED' | 'ARCHIVED'
  updatedAt: string
}
export const loadShopLinks = (words: string) =>
  authFetch<Page<ShopRow>>(`/api/v1/admin/shop-links?size=100&q=${encodeURIComponent(words)}`)
export const changeShopStatus = (id: number, status: ShopRow['status']) =>
  authFetch<unknown>(`/api/v1/admin/shop-links/${id}/status`, 'PUT', { status })

/** A breed photo with the NGO's written permission, as recorded by an admin. */
export type BreedPhoto = {
  mediaId: number
  alt: string
  credit: string
  givenBy: string
  givenOn: string
  keptAt: string
  addedAt: string
}
export type BreedPhotoForm = Pick<BreedPhoto, 'alt' | 'credit' | 'givenBy' | 'givenOn' | 'keptAt'>

export const loadBreedPhotos = (breedId: number) =>
  authFetch<BreedPhoto[]>(`/api/v1/admin/breeds/${breedId}/photos`)
export const removeBreedPhoto = (breedId: number, mediaId: number) =>
  authFetch<BreedPhoto[]>(`/api/v1/admin/breeds/${breedId}/photos/${mediaId}`, 'DELETE')

export async function addBreedPhoto(breedId: number, file: File, record: BreedPhotoForm) {
  const form = new FormData()
  form.append('photo', await shrinkPhoto(file), 'photo.jpg')
  for (const [name, value] of Object.entries(record)) form.append(name, value)
  const reply = await authRequest(`/api/v1/admin/breeds/${breedId}/photos`, {
    method: 'POST',
    body: form,
  })
  const body = await reply.json().catch(() => undefined)
  if (!reply.ok) throw new ApiError(reply.status, body?.code ?? 'unknown')
  return body as BreedPhoto[]
}

export const loadContent = (kind: ContentKind, words: string) =>
  authFetch<Page<ContentRow>>(`/api/v1/admin/${kind}?size=100&q=${encodeURIComponent(words)}`)
export const changeContentStatus = (kind: ContentKind, id: number, status: ContentStatus) =>
  authFetch<unknown>(`/api/v1/admin/${kind}/${id}/status`, 'PUT', { status })

/** A vet's sign-off, typed in by an admin after the vet has read the document. */
export type VetReview = { name: string; registrationNo: string; reviewedAt: string }
export const recordVetReview = (kind: ContentKind, id: number, review: VetReview) =>
  authFetch<unknown>(`/api/v1/admin/${kind}/${id}/review`, 'PUT', review)

export const loadSuggestions = () => authFetch<Page<Suggestion>>('/api/v1/admin/suggestions')
export const reviewSuggestion = (id: number, status: 'ACCEPTED' | 'REJECTED') =>
  authFetch<unknown>(`/api/v1/admin/suggestions/${id}`, 'PUT', { status })

export const loadTechnicalSettings = () => authFetch<TechnicalSetting[]>('/api/v1/admin/settings')
export const loadSiteSettings = () =>
  authFetch<Record<string, Record<string, unknown>>>('/api/v1/admin/site-settings')
export const changeSiteSetting = (key: string, value: Record<string, unknown>) =>
  authFetch<unknown>(`/api/v1/admin/site-settings/${encodeURIComponent(key)}`, 'PUT', { value })

/** What an OWNER or ADMIN may do to another account. The server decides again on every call (AccessPolicy). */
export function allowedActions(me: Role, them: Pick<AdminUser, 'role'>) {
  const touchable = me === 'OWNER' ? them.role !== 'OWNER' : me === 'ADMIN' && them.role === 'USER'
  return {
    disable: touchable,
    remove: touchable,
    changeRole: me === 'OWNER' && them.role !== 'OWNER',
  }
}
