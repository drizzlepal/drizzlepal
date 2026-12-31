import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";

const { permission, backupApi } = vi.hoisted(() => ({
  permission: { export: true, import: true, delete: true },
  backupApi: {
    fetchSystemBackups: vi.fn(),
    exportSystemBackup: vi.fn(),
    fetchSystemBackupDownload: vi.fn(),
    importStoredSystemBackup: vi.fn(),
    importSystemBackupFile: vi.fn(),
    deleteSystemBackup: vi.fn(),
  },
}));

vi.mock("@/components/permission", () => ({
  useHasResource: (resourceId?: string) => {
    if (!resourceId) return true;
    if (resourceId.endsWith(".export")) return permission.export;
    if (resourceId.endsWith(".import")) return permission.import;
    if (resourceId.endsWith(".delete")) return permission.delete;
    return true;
  },
}));

vi.mock("@/lib/client/apis/system-backup-api", () => backupApi);

// @workspace/ui 的 Table 依赖 ResizeObserver，jsdom 未提供。
class ResizeObserverStub {
  observe() {}
  unobserve() {}
  disconnect() {}
}
vi.stubGlobal("ResizeObserver", ResizeObserverStub);

import { SystemBackupPanel } from "@/components/settings/system-backup-panel";

const RECORD = {
  id: "bk-1",
  fileName: "backup-20261016-001500.zip",
  fileSize: 1536,
  tableCount: 12,
  rowCount: 3456,
  objectCount: 7,
  objectBytes: 8192,
  createdAt: "2026-10-16T00:15:00",
};

describe("SystemBackupPanel", () => {
  beforeEach(() => {
    permission.export = true;
    permission.import = true;
    permission.delete = true;
    backupApi.fetchSystemBackups.mockReset();
    backupApi.exportSystemBackup.mockReset();
    backupApi.fetchSystemBackupDownload.mockReset();
    backupApi.importStoredSystemBackup.mockReset();
    backupApi.importSystemBackupFile.mockReset();
    backupApi.deleteSystemBackup.mockReset();
    backupApi.fetchSystemBackups.mockResolvedValue([RECORD]);
  });

  it("renders backup history with human readable size", async () => {
    render(<SystemBackupPanel />);

    expect(
      await screen.findByText("backup-20261016-001500.zip"),
    ).toBeInTheDocument();
    expect(screen.getByText("1.5 KB")).toBeInTheDocument();
    expect(screen.getByText("12")).toBeInTheDocument();
    expect(screen.getByText("3456")).toBeInTheDocument();
    expect(screen.getByText("7")).toBeInTheDocument();
    expect(backupApi.fetchSystemBackups).toHaveBeenCalled();
  });

  it("shows export/import/delete actions when permitted", async () => {
    render(<SystemBackupPanel />);

    expect(
      await screen.findByRole("button", { name: /立即备份/ }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("button", { name: /导入本地备份/ }),
    ).toBeInTheDocument();
    expect(
      await screen.findByRole("button", { name: /^下载$/ }),
    ).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /^导入$/ })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /^删除$/ })).toBeInTheDocument();
  });

  it("keeps download visible but hides write actions without permission", async () => {
    permission.export = false;
    permission.import = false;
    permission.delete = false;

    render(<SystemBackupPanel />);

    expect(
      await screen.findByRole("button", { name: /^下载$/ }),
    ).toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /立即备份/ }),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /导入本地备份/ }),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /^导入$/ }),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /^删除$/ }),
    ).not.toBeInTheDocument();
  });

  it("shows an empty state when there is no backup", async () => {
    backupApi.fetchSystemBackups.mockResolvedValue([]);

    render(<SystemBackupPanel />);

    expect(await screen.findByText("暂无备份")).toBeInTheDocument();
  });

  it("imports a stored backup after destructive confirmation and reloads", async () => {
    const user = userEvent.setup();
    backupApi.importStoredSystemBackup.mockResolvedValue({
      tableCount: 12,
      statementCount: 340,
      durationMs: 520,
    });

    render(<SystemBackupPanel />);
    await screen.findByText("backup-20261016-001500.zip");

    await user.click(screen.getByRole("button", { name: /^导入$/ }));

    const dialog = await screen.findByRole("dialog");
    expect(dialog).toHaveTextContent("覆盖同主键数据（不删除库中多余数据）");

    await user.click(within(dialog).getByRole("button", { name: "导入" }));

    await waitFor(() =>
      expect(backupApi.importStoredSystemBackup).toHaveBeenCalledWith("bk-1"),
    );
    await waitFor(() =>
      expect(backupApi.fetchSystemBackups).toHaveBeenCalledTimes(2),
    );
  });

  it("cancels the import when the confirmation is dismissed", async () => {
    const user = userEvent.setup();

    render(<SystemBackupPanel />);
    await screen.findByText("backup-20261016-001500.zip");

    await user.click(screen.getByRole("button", { name: /^导入$/ }));
    const dialog = await screen.findByRole("dialog");
    await user.click(within(dialog).getByRole("button", { name: "取消" }));

    expect(backupApi.importStoredSystemBackup).not.toHaveBeenCalled();
  });
});
