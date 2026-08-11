export interface TagFormState {
  name: string;
  categoryId: string;
  color: string;
  description: string;
}

export const EMPTY_TAG_FORM: TagFormState = {
  name: "",
  categoryId: "",
  color: "",
  description: "",
};
