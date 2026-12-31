// Medgo API - 医院挂号管理端（科室/医生/号源排班/挂号单）。
// 路径以 /api/ 开头，serverFetch 直通后端网关（/api/admin/medgo/** → medgo 服务），
// 统一经 Server Action 错误处理中间件转发。

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/medgo-api")>("medgo");

export const fetchMedgoDepartments = api.fetchMedgoDepartments;
export const createMedgoDepartment = api.createMedgoDepartment;
export const updateMedgoDepartment = api.updateMedgoDepartment;
export const deleteMedgoDepartment = api.deleteMedgoDepartment;
export const fetchMedgoDoctors = api.fetchMedgoDoctors;
export const createMedgoDoctor = api.createMedgoDoctor;
export const updateMedgoDoctor = api.updateMedgoDoctor;
export const setMedgoDoctorAccepting = api.setMedgoDoctorAccepting;
export const deleteMedgoDoctor = api.deleteMedgoDoctor;
export const fetchMedgoShifts = api.fetchMedgoShifts;
export const generateMedgoShifts = api.generateMedgoShifts;
export const updateMedgoShift = api.updateMedgoShift;
export const closeMedgoShift = api.closeMedgoShift;
export const openMedgoShift = api.openMedgoShift;
export const fetchMedgoRegistrations = api.fetchMedgoRegistrations;
export const completeMedgoRegistration = api.completeMedgoRegistration;
export const refundMedgoShiftRegistrations = api.refundMedgoShiftRegistrations;
