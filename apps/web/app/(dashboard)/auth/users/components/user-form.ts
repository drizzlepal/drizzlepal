import type { AdminUser, UserStatus } from "@workspace/domains-auth/domain";

export const USER_STATUSES: UserStatus[] = [
  "ACTIVE",
  "INACTIVE",
  "LOCKED",
  "DELETED",
];

export interface UserFormState {
  id: string;
  username: string;
  password: string;
  email: string;
  mobile: string;
  status: UserStatus;
  roleIds: string[];
}

export const EMPTY_FORM: UserFormState = {
  id: "",
  username: "",
  password: "",
  email: "",
  mobile: "",
  status: "ACTIVE",
  roleIds: [],
};

export function toFormState(user: AdminUser): UserFormState {
  return {
    id: user.id,
    username: user.username,
    password: "",
    email: user.email ?? "",
    mobile: user.mobile ?? "",
    status: user.status,
    roleIds: user.roleIds ?? [],
  };
}
