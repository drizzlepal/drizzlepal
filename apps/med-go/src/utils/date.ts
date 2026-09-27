const WEEKDAYS = ["周日", "周一", "周二", "周三", "周四", "周五", "周六"]

export function addDays(base: Date, days: number): Date {
  const d = new Date(base)
  d.setDate(d.getDate() + days)
  return d
}

export function formatDate(d: Date): string {
  const m = `${d.getMonth() + 1}`.padStart(2, "0")
  const day = `${d.getDate()}`.padStart(2, "0")
  return `${d.getFullYear()}-${m}-${day}`
}

export function weekdayOf(d: Date): string {
  return WEEKDAYS[d.getDay()]
}

export function nextDays(count: number): Array<{ date: string; weekday: string; label: string }> {
  const today = new Date()
  return Array.from({ length: count }).map((_, i) => {
    const d = addDays(today, i)
    const label = i === 0 ? "今天" : i === 1 ? "明天" : `${d.getMonth() + 1}/${d.getDate()}`
    return { date: formatDate(d), weekday: weekdayOf(d), label }
  })
}

export function formatMoney(fee: number): string {
  return `¥${fee.toFixed(0)}`
}