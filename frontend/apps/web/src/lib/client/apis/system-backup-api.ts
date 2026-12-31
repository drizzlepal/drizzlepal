// System backup API - composition root: binds the transport-agnostic system
// backup request definitions (@workspace/domains-auth/infrastructure) to the
// Next.js server transport (serverFetch), routed through the centralized
// Server Action error middleware.

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/system-backup-api")>(
  "system-backup",
);

export const fetchSystemBackups = api.fetchSystemBackups;
export const exportSystemBackup = api.exportSystemBackup;
export const fetchSystemBackupDownload = api.fetchSystemBackupDownload;
export const importStoredSystemBackup = api.importStoredSystemBackup;
export const importSystemBackupFile = api.importSystemBackupFile;
export const deleteSystemBackup = api.deleteSystemBackup;

export type {
  SystemBackupDownloadInfo,
  SystemBackupImportResult,
  SystemBackupRecord,
} from "@workspace/domains-auth/domain";
