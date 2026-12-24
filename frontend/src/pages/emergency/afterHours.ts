/** Between 9 pm and 8 am in India most clinics are shut, so the Emergency page says so first. */
export function isAfterHours(now: Date): boolean {
  const hour = Number(
    new Intl.DateTimeFormat('en-GB', {
      timeZone: 'Asia/Kolkata',
      hour: '2-digit',
      hourCycle: 'h23',
    }).format(now),
  )
  return hour >= 21 || hour < 8
}
