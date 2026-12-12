export async function fetchPing(): Promise<{ status: string }> {
  const response = await fetch('/api/v1/ping')
  if (!response.ok) throw new Error(`Ping failed with status ${response.status}`)
  return response.json()
}
