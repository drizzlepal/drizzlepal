import Taro from "@tarojs/taro"
import type { BookingOrder, Patient } from "./types"

const ORDER_KEY = "med_go_orders"
const PATIENT_KEY = "med_go_patient"

export function getOrders(): BookingOrder[] {
  try {
    return (Taro.getStorageSync(ORDER_KEY) as BookingOrder[] | undefined) ?? []
  } catch {
    return []
  }
}

export function saveOrders(orders: BookingOrder[]): void {
  try {
    Taro.setStorageSync(ORDER_KEY, orders)
  } catch {
    /* noop */
  }
}

export function getPatient(): Patient | null {
  try {
    return (Taro.getStorageSync(PATIENT_KEY) as Patient | undefined) ?? null
  } catch {
    return null
  }
}

export function savePatient(patient: Patient): void {
  try {
    Taro.setStorageSync(PATIENT_KEY, patient)
  } catch {
    /* noop */
  }
}