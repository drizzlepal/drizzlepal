import type { AdminUser } from "@workspace/domains-auth/domain";

export interface UserFormState {
  id: string;
  username: string;
  password: string;
  email: string;
  mobile: string;
  roleIds: string[];
}

export const EMPTY_FORM: UserFormState = {
  id: "",
  username: "",
  password: "",
  email: "",
  mobile: "",
  roleIds: [],
};

export function toFormState(user: AdminUser): UserFormState {
  return {
    id: user.id,
    username: user.username,
    password: "",
    email: user.email ?? "",
    mobile: user.mobile ?? "",
    roleIds: user.roleIds ?? [],
  };
}