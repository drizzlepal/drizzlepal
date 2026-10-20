import { describe, expect, it, vi } from "vitest";

import type { ApiRequest } from "@workspace/commons/transport";

import { createSystemBackupApi } from "./system-backup-api";

describe("createSystemBackupApi", () => {
  it("exports a backup and lists backup history", async () => {
    const request = vi.fn(async () => ({}));
    const api = createSystemBackupApi(request as ApiRequest);

    await api.exportSystemBackup();
    await api.fetchSystemBackups();

    expect(request).toHaveBeenNthCalledWith(1, "/api/admin/system-backups", {
      method: "POST",
    });
    expect(request).toHaveBeenNthCalledWith(2, "/api/admin/system-backups");
  });

  it("requests the presigned download url for a backup", async () => {
    const request = vi.fn(async () => ({
      url: "https://x/y.zip",
      fileName: "y.zip",
    }));
    const api = createSystemBackupApi(request as ApiRequest);

    const info = await api.fetchSystemBackupDownload("bk-1");

    expect(request).toHaveBeenCalledWith(
      "/api/admin/system-backups/bk-1/download",
    );
    expect(info).toEqual({ url: "https://x/y.zip", fileName: "y.zip" });
  });

  it("imports a stored backup by id", async () => {
    const request = vi.fn(async () => ({
      tableCount: 3,
      statementCount: 12,
      objectCount: 5,
      durationMs: 42,
    }));
    const api = createSystemBackupApi(request as ApiRequest);

    const result = await api.importStoredSystemBackup("bk-1");

    expect(request).toHaveBeenCalledWith(
      "/api/admin/system-backups/bk-1/import",
      {
        method: "POST",
      },
    );
    expect(result).toEqual({
      tableCount: 3,
      statementCount: 12,
      objectCount: 5,
      durationMs: 42,
    });
  });

  it("uploads a local backup file as FormData field `file`", async () => {
    const request = vi.fn(async () => ({}));
    const api = createSystemBackupApi(request as ApiRequest);
    const file = new File(["zip-bytes"], "backup-20261016-001500.zip", {
      type: "application/zip",
    });

    await api.importSystemBackupFile(file);

    const call = request.mock.calls[0] as
      | [string, { method?: string; body?: FormData } | undefined]
      | undefined;
    const options = call?.[1];
    expect(call?.[0]).toBe("/api/admin/system-backups/import");
    expect(options?.method).toBe("POST");
    expect(options?.body).toBeInstanceOf(FormData);
    expect((options?.body as FormData).get("file")).toBe(file);
  });

  it("deletes a backup record", async () => {
    const request = vi.fn(async () => undefined);
    const api = createSystemBackupApi(request as ApiRequest);

    await api.deleteSystemBackup("bk-9");

    expect(request).toHaveBeenCalledWith("/api/admin/system-backups/bk-9", {
      method: "DELETE",
    });
  });
});
