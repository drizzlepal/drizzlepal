// 公共标签选择器使用的 API 适配：把 Next server actions 聚合成业务组件所需接口。

import {
  createTag,
  createTagCategory,
  deleteTag,
  deleteTagCategory,
  fetchTag,
  updateTag,
  updateTagCategory,
} from "./tag-api";

export const tagPickerApi = {
  fetchTag,
  createTag,
  updateTag,
  deleteTag,
  createTagCategory,
  updateTagCategory,
  deleteTagCategory,
};
