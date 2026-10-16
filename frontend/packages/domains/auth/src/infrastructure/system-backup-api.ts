// Auth infrastructure - system data backup request definitions
// (/api/admin/system-backups): export / list / download / import / delete.
// 传输无关：具体 token 解析与网关地址由应用组合根注入的 ApiRequest 提供。

import type { ApiRequest } from "@workspace/commons/transport";

import type {
  SystemBackupDownloadInfo,
  SystemBackupImportResult,
  SystemBackupRecord,
} from "../domain";

export function createSystemBackupApi(request: ApiRequest) {
  return {
    /** 立即导出当前数据为备份文件，返回新建的备份记录。 */
    exportSystemBackup: () =>
      request<SystemBackupRecord>("/api/admin/system-backups", {
        method: "POST",
      }),

    /** 备份历史（后端已按创建时间倒序，最多 100 条）。 */
    fetchSystemBackups: () =>
      request<SystemBackupRecord[]>("/api/admin/system-backups"),

    /** 取某条备份的预签名下载地址 { url, fileName }。 */
    fetchSystemBackupDownload: (id: string) =>
      request<SystemBackupDownloadInfo>(
        `/api/admin/system-backups/${id}/download`,
      ),

    /** 用服务端已保存的备份覆盖导入。 */
    importStoredSystemBackup: (id: string) =>
      request<SystemBackupImportResult>(
        `/api/admin/system-backups/${id}/import`,
        { method: "POST" },
      ),

    /** 上传本地 zip 备份并导入（multipart，字段名 file）。 */
    importSystemBackupFile: (file: File) => {
      const formData = new FormData();
      formData.append("file", file);
      return request<SystemBackupImportResult>(
        "/api/admin/system-backups/import",
        {
          method: "POST",
          body: formData,
        },
      );
    },

    /** 删除一条备份记录（204）。 */
    deleteSystemBackup: (id: string) =>
      request<void>(`/api/admin/system-backups/${id}`, { method: "DELETE" }),
  };
}
