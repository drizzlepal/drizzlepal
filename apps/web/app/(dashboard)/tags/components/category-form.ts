import { ROOT_VALUE } from "./tree-utils";

export interface CategoryFormState {
  name: string;
  parentId: string;
  sort: string;
  description: string;
}

export const EMPTY_CATEGORY_FORM: CategoryFormState = {
  name: "",
  parentId: ROOT_VALUE,
  sort: "0",
  description: "",
};
