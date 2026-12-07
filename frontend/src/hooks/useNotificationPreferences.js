import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useAuth } from '../context/AuthContext'
import { api } from '../lib/api'

const endpoint = '/api/notifications/preferences'

export function useNotificationPreferences() {
  const { user } = useAuth()
  const client = useQueryClient()
  const queryKey = ['notification-preferences', user?.id]
  const query = useQuery({
    queryKey,
    enabled: Boolean(user?.id),
    queryFn: async () => (await api.get(endpoint)).data,
  })
  const mutation = useMutation({
    mutationFn: async (jobAlertsVisible) => (await api.put(endpoint, { jobAlertsVisible })).data,
    onSuccess: (data) => client.setQueryData(queryKey, data),
  })

  return {
    jobAlertsVisible: query.data?.jobAlertsVisible ?? true,
    setJobAlertsVisible: mutation.mutate,
    busy: query.isPending || mutation.isPending,
    error: mutation.error || query.error,
  }
}
