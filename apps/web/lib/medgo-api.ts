// Medgo API - 医院挂号管理端（科室/医生/号源排班/挂号单）。
// 路径以 /api/ 开头，serverFetch 直通后端网关（/api/admin/medgo/** → medgo 服务）。

"use server";

import { serverFetch } from "./server/fetch";
import type {
  MedgoDepartment,
  MedgoDepartmentPayload,
  MedgoDoctor,
  MedgoDoctorPayload,
  MedgoPageResult,
  MedgoRegistration,
  MedgoRegistrationStatus,
  MedgoShift,
  MedgoShiftGeneratePayload,
  MedgoShiftUpdatePayload,
} from "./models/medgo.model";

function toQuery(query: Record<string, string | number | undefined>): string {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query)) {
    if (value !== undefined && value !== "") params.set(key, String(value));
  }
  return params.toString();
}

export async function fetchMedgoDepartments(page = 1, size = 100) {
  return serverFetch<MedgoPageResult<MedgoDepartment>>(
    `/api/admin/medgo/departments?${toQuery({ page, size })}`,
  );
}

export async function createMedgoDepartment(payload: MedgoDepartmentPayload) {
  return serverFetch<MedgoDepartment>("/api/admin/medgo/departments", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function updateMedgoDepartment(id: string, payload: MedgoDepartmentPayload) {
  return serverFetch<MedgoDepartment>(`/api/admin/medgo/departments/${id}`, {
    method: "PUT",
    body: JSON.stringify(payload),
  });
}

export async function deleteMedgoDepartment(id: string) {
  return serverFetch<void>(`/api/admin/medgo/departments/${id}`, { method: "DELETE" });
}

export async function fetchMedgoDoctors(query: {
  deptId?: string;
  keyword?: string;
  page?: number;
  size?: number;
}) {
  return serverFetch<MedgoPageResult<MedgoDoctor>>(
    `/api/admin/medgo/doctors?${toQuery({
      deptId: query.deptId,
      keyword: query.keyword,
      page: query.page ?? 1,
      size: query.size ?? 20,
    })}`,
  );
}

export async function createMedgoDoctor(payload: MedgoDoctorPayload) {
  return serverFetch<MedgoDoctor>("/api/admin/medgo/doctors", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function updateMedgoDoctor(id: string, payload: MedgoDoctorPayload) {
  return serverFetch<MedgoDoctor>(`/api/admin/medgo/doctors/${id}`, {
    method: "PUT",
    body: JSON.stringify(payload),
  });
}

export async function setMedgoDoctorAccepting(id: string, accepting: boolean) {
  return serverFetch<MedgoDoctor>(
    `/api/admin/medgo/doctors/${id}/accepting?accepting=${accepting}`,
    { method: "PUT" },
  );
}

export async function deleteMedgoDoctor(id: string) {
  return serverFetch<void>(`/api/admin/medgo/doctors/${id}`, { method: "DELETE" });
}

export async function fetchMedgoShifts(query: {
  doctorId?: string;
  deptId?: string;
  dateFrom?: string;
  dateTo?: string;
  page?: number;
  size?: number;
}) {
  return serverFetch<MedgoPageResult<MedgoShift>>(
    `/api/admin/medgo/shifts?${toQuery({
      doctorId: query.doctorId,
      deptId: query.deptId,
      dateFrom: query.dateFrom,
      dateTo: query.dateTo,
      page: query.page ?? 1,
      size: query.size ?? 20,
    })}`,
  );
}

export async function generateMedgoShifts(payload: MedgoShiftGeneratePayload) {
  return serverFetch<{ created: number }>("/api/admin/medgo/shifts/generate", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function updateMedgoShift(id: string, payload: MedgoShiftUpdatePayload) {
  return serverFetch<MedgoShift>(`/api/admin/medgo/shifts/${id}`, {
    method: "PUT",
    body: JSON.stringify(payload),
  });
}

export async function closeMedgoShift(id: string) {
  return serverFetch<MedgoShift>(`/api/admin/medgo/shifts/${id}/close`, { method: "PUT" });
}

export async function openMedgoShift(id: string) {
  return serverFetch<MedgoShift>(`/api/admin/medgo/shifts/${id}/open`, { method: "PUT" });
}

export async function fetchMedgoRegistrations(query: {
  keyword?: string;
  status?: MedgoRegistrationStatus;
  deptId?: string;
  dateFrom?: string;
  page?: number;
  size?: number;
}) {
  return serverFetch<MedgoPageResult<MedgoRegistration>>(
    `/api/admin/medgo/registrations?${toQuery({
      keyword: query.keyword,
      status: query.status,
      deptId: query.deptId,
      dateFrom: query.dateFrom,
      page: query.page ?? 1,
      size: query.size ?? 20,
    })}`,
  );
}

export async function completeMedgoRegistration(id: string) {
  return serverFetch<MedgoRegistration>(
    `/api/admin/medgo/registrations/${id}/complete`,
    { method: "PUT" },
  );
}

export async function refundMedgoShiftRegistrations(shiftId: string) {
  return serverFetch<{ refunded: number }>(
    `/api/admin/medgo/registrations/refund-shift/${shiftId}`,
    { method: "PUT" },
  );
}
