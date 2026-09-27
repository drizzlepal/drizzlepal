import { addDays, formatDate, weekdayOf } from "../utils/date"
import { BANNERS, DEPARTMENTS, DOCTORS, NEWS, STUDIOS } from "./data"
import { getOrders, saveOrders } from "./storage"
import type {
  Banner,
  BookingOrder,
  Dept,
  Doctor,
  HospitalNews,
  Patient,
  ScheduleDay,
  ScheduleZone,
  SourceItem,
  Studio,
} from "./types"

function delay(ms = 200): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

function hashOf(input: string): number {
  let h = 0
  for (let i = 0; i < input.length; i += 1) {
    h = (h * 31 + input.charCodeAt(i)) % 100000
  }
  return h
}

function findDept(id: string): Dept | undefined {
  return DEPARTMENTS.find((d) => d.id === id)
}

export function deptName(id: string): string {
  return findDept(id)?.name ?? "未知科室"
}

export function doctorById(id: string): Doctor | undefined {
  return DOCTORS.find((d) => d.id === id)
}

export async function loadBanners(): Promise<Banner[]> {
  await delay()
  return BANNERS
}

export async function loadNews(limit?: number): Promise<HospitalNews[]> {
  await delay()
  return limit ? NEWS.slice(0, limit) : NEWS
}

export async function loadRecommendedDoctors(): Promise<Doctor[]> {
  await delay()
  return DOCTORS.filter((d) => d.isRecommended)
}

export async function loadStudios(): Promise<Studio[]> {
  await delay()
  return STUDIOS
}

export async function loadDeptTree(): Promise<Dept[]> {
  await delay()
  return DEPARTMENTS.filter((d) => d.parentId === null).sort((a, b) => a.sort - b.sort)
}

export async function loadChildren(deptId: string): Promise<Dept[]> {
  await delay(120)
  return DEPARTMENTS.filter((d) => d.parentId === deptId).sort((a, b) => a.sort - b.sort)
}

export async function loadDoctorsByDept(deptId: string): Promise<Doctor[]> {
  await delay()
  return DOCTORS.filter((d) => d.deptId === deptId)
}

export async function loadStudioDoctors(studioId: string): Promise<Doctor[]> {
  await delay()
  const studio = STUDIOS.find((s) => s.id === studioId)
  if (!studio) return []
  return DOCTORS.filter((d) => studio.doctorIds.includes(d.id))
}

export async function searchDoctors(keyword: string): Promise<Doctor[]> {
  await delay()
  if (!keyword.trim()) return DOCTORS
  const kw = keyword.trim().toLowerCase()
  return DOCTORS.filter((d) => {
    return (
      d.name.toLowerCase().includes(kw) ||
      deptName(d.deptId).includes(kw) ||
      d.title.includes(kw) ||
      d.skills.some((s) => s.includes(kw))
    )
  })
}

function buildZone(doctor: Doctor, date: string, zoneId: string, label: string, range: string): ScheduleZone {
  const base = hashOf(`${doctor.id}@${date}@${zoneId}`)
  const total = 8 + (base % 13)
  const remain = base % 3 === 0 ? 0 : 1 + (base % total)
  const fee = 20 + (base % 4) * 10 + (doctor.title.includes("主任") ? 20 : 0)
  return { id: zoneId, label, timeRange: range, fee, total, remain }
}

export async function loadDoctorSchedule(doctorId: string, days = 7): Promise<ScheduleDay[]> {
  await delay()
  const doctor = doctorById(doctorId)
  if (!doctor) return []
  const today = new Date()
  const list: ScheduleDay[] = []
  for (let i = 0; i < days; i += 1) {
    const date = formatDate(addDays(today, i))
    const zones: ScheduleZone[] = [
      buildZone(doctor, date, `${date}-am`, "上午", "08:00-12:00"),
      buildZone(doctor, date, `${date}-pm`, "下午", "13:30-17:00"),
    ]
    const nightHash = hashOf(`${doctor.id}@${date}-night`)
    if (nightHash % 3 === 0) {
      zones.push(buildZone(doctor, date, `${date}-night`, "夜间", "18:00-20:00"))
    }
    list.push({ date, weekday: weekdayOf(addDays(today, i)), zones })
  }
  return list
}

function slotTimes(range: string, doctorId: string): Array<{ label: string; base: number }> {
  const [start, end] = range.split("-")
  const [sh, sm] = start.split(":").map(Number)
  const [eh] = end.split(":").map(Number)
  const result: Array<{ label: string; base: number }> = []
  let h = sh
  let m = sm
  while (h < eh) {
    const label = `${`${h}`.padStart(2, "0")}:${`${m}`.padStart(2, "0")}-${`${h + 1}`.padStart(2, "0")}:${`${m}`.padStart(2, "0")}`
    result.push({ label, base: hashOf(`${doctorId}@${label}`) })
    m += 30
    if (m >= 60) {
      m -= 60
      h += 1
    }
  }
  return result
}

export async function loadSources(doctorId: string, date: string, zoneId: string): Promise<SourceItem[]> {
  await delay()
  const doctor = doctorById(doctorId)
  const zone = await findZone(doctorId, date, zoneId)
  if (!doctor || !zone) return []
  return slotTimes(zone.timeRange, doctorId).map((slot, i) => {
    const remain = slot.base % 5
    return {
      id: `${zoneId}-${i}`,
      timeLabel: slot.label,
      fee: zone.fee,
      remain: remain === 0 ? 0 : 1 + (slot.base % 3),
    }
  })
}

export async function findZone(doctorId: string, date: string, zoneId: string): Promise<ScheduleZone | null> {
  const days = await loadDoctorSchedule(doctorId, 14)
  for (const day of days) {
    if (day.date !== date) continue
    const zone = day.zones.find((z) => z.id === zoneId)
    if (zone) return zone
  }
  return null
}

export async function reserveSource(
  doctorId: string,
  date: string,
  zoneId: string,
  sourceId: string,
  patient: Patient,
): Promise<BookingOrder> {
  await delay(300)
  const doctor = doctorById(doctorId)
  const zone = await findZone(doctorId, date, zoneId)
  if (!doctor || !zone) {
    throw new Error("号源不存在或已失效")
  }
  const source = (await loadSources(doctorId, date, zoneId)).find((s) => s.id === sourceId)
  if (!source || source.remain <= 0) {
    throw new Error("该号源已被抢完，请选择其他时段")
  }
  const order: BookingOrder = {
    id: `ord-${Date.now()}`,
    doctorId,
    doctorName: doctor.name,
    doctorTitle: doctor.title,
    deptName: deptName(doctor.deptId),
    date,
    weekday: weekdayOf(new Date(`${date}T00:00:00`)),
    zoneLabel: zone.label,
    timeText: source.timeLabel,
    fee: source.fee,
    patient,
    status: "pending",
    createdAt: formatDate(new Date()),
  }
  const orders = getOrders()
  saveOrders([order, ...orders])
  return order
}

export async function cancelOrder(orderId: string): Promise<BookingOrder> {
  await delay(300)
  const orders = getOrders()
  const target = orders.find((o) => o.id === orderId)
  if (!target) throw new Error("订单不存在")
  const next = orders.map((o) => (o.id === orderId ? { ...o, status: "cancelled" as const } : o))
  saveOrders(next)
  return next.find((o) => o.id === orderId) ?? target
}

export function listOrders(): BookingOrder[] {
  return getOrders()
}