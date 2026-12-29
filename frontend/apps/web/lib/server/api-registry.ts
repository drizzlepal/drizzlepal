// 所有服务端 API 实现的注册表：集中暴露给 middleware 分发，避免逐个接口
// 手写 catch/序列化逻辑。

import * as adminApi from "./apis/admin-api";
import * as agenticApi from "./apis/agentic-api";
import * as auditApi from "./apis/audit-api";
import * as contentApi from "./apis/content-api";
import * as medgoApi from "./apis/medgo-api";
import * as messageApi from "./apis/message-api";
import * as portApi from "./apis/port-api";
import * as profileApi from "./apis/profile-api";
import * as resumeApi from "./apis/resume-api";
import * as scheduleApi from "./apis/schedule-api";
import * as settingsApi from "./apis/settings-api";
import * as systemBackupApi from "./apis/system-backup-api";
import * as tagApi from "./apis/tag-api";
import * as toolApi from "./apis/tool-api";

export const serverApiRegistry: Record<string, Record<string, unknown>> = {
  admin: adminApi,
  agentic: agenticApi,
  audit: auditApi,
  content: contentApi,
  medgo: medgoApi,
  message: messageApi,
  port: portApi,
  profile: profileApi,
  resume: resumeApi,
  schedule: scheduleApi,
  settings: settingsApi,
  "system-backup": systemBackupApi,
  tag: tagApi,
  tool: toolApi,
};
