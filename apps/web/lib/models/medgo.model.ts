// medgo（医院挂号）领域模型：与后端 medgo 子域 DTO 契约对齐。

export interface MedgoPageResult<T> {
  records: T[];
  total: number;
  page: number;
  size: number;
}

export interface MedgoDepartment {
  id: string;
  name: string;
  alias: string | null;
  description: string | null;
  sort: number;
}

export type MedgoDoctorTitle =
  | "CHIEF"
  | "ASSOCIATE_CHIEF"
  | "ATTENDING"
  | "RESIDENT";

export interface MedgoDoctor {
  id: string;
  deptId: string;
  deptName: string | null;
  name: string;
  title: MedgoDoctorTitle;
  titleLabel: string | null;
  skills: string[] | null;
  intro: string | null;
  avatar: string | null;
  accepting: boolean;
  browseCount: number;
}

export type MedgoSlotPeriod = "MORNING" | "AFTERNOON" | "NIGHT";

export interface MedgoShift {
  id: string;
  doctorId: string;
  doctorName: string | null;
  deptId: string;
  deptName: string | null;
  date: string;
  period: MedgoSlotPeriod;
  timeRange: string | null;
  fee: number;
  totalQuota: number;
  bookedQuota: number;
  availableQuota: number;
  status: "OPEN" | "CLOSED";
}

export type MedgoRegistrationStatus =
  | "PENDING"
  | "PAID"
  | "CANCELLED"
  | "COMPLETED"
  | "CLOSED";

export interface MedgoRegistration {
  id: string;
  serialNo: string;
  sessionId: string;
  patientName: string;
  patientPhone: string | null;
  patientIdCard: string | null;
  gender: "MALE" | "FEMALE" | "UNKNOWN";
  deptId: string | null;
  deptName: string | null;
  doctorId: string | null;
  doctorName: string | null;
  doctorTitle: string | null;
  shiftId: string;
  date: string | null;
  period: MedgoSlotPeriod | null;
  fee: number | null;
  status: MedgoRegistrationStatus;
  payChannel: string | null;
  remark: string | null;
  createdAt: string | null;
  paidAt: string | null;
  cancelledAt: string | null;
}

export interface MedgoDepartmentPayload {
  name: string;
  alias?: string | null;
  description?: string | null;
  sort?: number;
}

export interface MedgoDoctorPayload {
  deptId: string;
  name: string;
  title: MedgoDoctorTitle;
  skills?: string[] | null;
  intro?: string | null;
  avatar?: string | null;
  accepting?: boolean;
  studioId?: string | null;
}

export interface MedgoShiftGeneratePayload {
  doctorId: string;
  startDate: string;
  days: number;
  periods: MedgoSlotPeriod[];
  timeRange: string;
  fee: number;
  totalQuota: number;
}

export interface MedgoShiftUpdatePayload {
  timeRange: string;
  fee: number;
  totalQuota: number;
}

export const MEDGO_DOCTOR_TITLE_OPTIONS: { value: MedgoDoctorTitle; label: string }[] = [
  { value: "CHIEF", label: "主任医师" },
  { value: "ASSOCIATE_CHIEF", label: "副主任医师" },
  { value: "ATTENDING", label: "主治医师" },
  { value: "RESIDENT", label: "住院医师" },
];

export const MEDGO_PERIOD_OPTIONS: { value: MedgoSlotPeriod; label: string }[] = [
  { value: "MORNING", label: "上午" },
  { value: "AFTERNOON", label: "下午" },
  { value: "NIGHT", label: "夜间" },
];

export const MEDGO_REGISTRATION_STATUS_OPTIONS: { value: MedgoRegistrationStatus; label: string }[] = [
  { value: "PENDING", label: "待支付" },
  { value: "PAID", label: "已支付" },
  { value: "CANCELLED", label: "已取消" },
  { value: "COMPLETED", label: "已完成" },
  { value: "CLOSED", label: "已关闭" },
];

export function medgoPeriodLabel(period: MedgoSlotPeriod): string {
  return MEDGO_PERIOD_OPTIONS.find((option) => option.value === period)?.label ?? period;
}

export function medgoTitleLabel(title: string | null): string {
  if (!title) return "-";
  return (
    MEDGO_DOCTOR_TITLE_OPTIONS.find((option) => option.value === title)?.label ?? title
  );
}

export function medgoStatusLabel(status: MedgoRegistrationStatus): string {
  return (
    MEDGO_REGISTRATION_STATUS_OPTIONS.find((option) => option.value === status)?.label ??
    status
  );
}
