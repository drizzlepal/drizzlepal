// 所有服务端 API 实现的注册表：集中暴露给 middleware 分发，避免逐个接口
// 手写 catch/序列化逻辑。

import * as adminApi from "./domains/admin-api";
import * as agenticApi from "./domains/agentic-api";
import * as auditApi from "./domains/audit-api";
import * as canvasApi from "./domains/canvas-api";
import * as contentApi from "./domains/content-api";
import * as medgoApi from "./domains/medgo-api";
import * as messageApi from "./domains/message-api";
import * as portApi from "./domains/port-api";
import * as profileApi from "./domains/profile-api";
import * as resumeApi from "./domains/resume-api";
import * as scheduleApi from "./domains/schedule-api";
import * as settingsApi from "./domains/settings-api";
import * as systemBackupApi from "./domains/system-backup-api";
import * as tagApi from "./domains/tag-api";
import * as toolApi from "./domains/tool-api";

export const serverApiRegistry: Record<string, Record<string, unknown>> = {
  admin: adminApi,
  agentic: agenticApi,
  audit: auditApi,
  canvas: canvasApi,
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
