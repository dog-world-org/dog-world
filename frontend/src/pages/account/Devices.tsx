import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { authFetch, signOut, signOutAll } from '../../auth/session'
import { ErrorMessage } from '../../components/form'
import { describeDevice } from './describeDevice'

type Device = {
  id: string
  userAgent: string | null
  ip: string
  createdAt: string
  lastUsedAt: string
  current: boolean
}

const BUTTON = 'rounded-lg border border-gray-400 px-4 py-2'

export default function Devices() {
  const { t } = useTranslation()
  const queryClient = useQueryClient()
  const devices = useQuery({
    queryKey: ['sessions'],
    queryFn: () => authFetch<Device[]>('/api/v1/me/sessions'),
  })

  const signOutOne = useMutation({
    mutationFn: async (device: Device) => {
      if (device.current) return signOut()
      await authFetch(`/api/v1/me/sessions/${device.id}`, 'DELETE')
      await queryClient.invalidateQueries({ queryKey: ['sessions'] })
    },
  })
  const signOutEverywhere = useMutation({ mutationFn: signOutAll })

  const when = (time: string) =>
    new Intl.DateTimeFormat('en-IN', {
      dateStyle: 'medium',
      timeStyle: 'short',
      timeZone: 'Asia/Kolkata',
    }).format(new Date(time))

  return (
    <section className="space-y-3">
      <h2 className="text-xl font-semibold">{t('account.devices')}</h2>
      <ErrorMessage error={devices.error ?? signOutOne.error ?? signOutEverywhere.error} />
      <ul className="divide-y divide-gray-200">
        {devices.data?.map((device) => (
          <li key={device.id} className="flex items-center justify-between gap-4 py-3">
            <div>
              <p className="font-medium">
                {describeDevice(device.userAgent) || t('account.unknownDevice')}
                {device.current && ` (${t('account.thisDevice')})`}
              </p>
              <p className="text-sm text-gray-600">
                {device.ip} ·{' '}
                {t('account.times', {
                  created: when(device.createdAt),
                  used: when(device.lastUsedAt),
                })}
              </p>
            </div>
            <button type="button" className={BUTTON} onClick={() => signOutOne.mutate(device)}>
              {t('header.signOut')}
            </button>
          </li>
        ))}
      </ul>
      <button type="button" className={BUTTON} onClick={() => signOutEverywhere.mutate()}>
        {t('account.signOutAll')}
      </button>
    </section>
  )
}
