export interface Dept {
  id: string
  name: string
  parentId: string | null
  intro?: string
  sort: number
}

export interface Doctor {
  id: string
  name: string
  avatarUrl?: string
  title: string
  deptId: string
  skills: string[]
  intro: string
  rating: number
  browseCount: number
  isRecommended?: boolean
  studioId?: string
}

export interface Studio {
  id: string
  name: string
  intro: string
  doctorIds: string[]
}

export interface Banner {
  id: string
  image?: string
  title: string
  subtitle?: string
  link?: string
}

export interface HospitalNews {
  id: string
  title: string
  summary: string
  date: string
  coverColor: string
  externalUrl?: string
}

export interface ScheduleZone {
  id: string
  label: string
  timeRange: string
  fee: number
  total: number
  remain: number
}

export interface ScheduleDay {
  date: string
  weekday: string
  zones: ScheduleZone[]
}

export interface SourceItem {
  id: string
  timeLabel: string
  fee: number
  remain: number
}

export interface Patient {
  name: string
  idCard: string
  phone: string
  cardNo: string
}

export type OrderStatus = "pending" | "done" | "cancelled"

export interface BookingOrder {
  id: string
  doctorId: string
  doctorName: string
  doctorTitle: string
  deptName: string
  date: string
  weekday: string
  zoneLabel: string
  timeText: string
  fee: number
  patient: Patient
  status: OrderStatus
  createdAt: string
}

export interface Hotline {
  label: string
  phone: string
}

export interface HospitalLocation {
  latitude: number
  longitude: number
  name: string
  address: string
}