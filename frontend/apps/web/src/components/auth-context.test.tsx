import { act, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

const { fetchSessionAuthInfoMock } = vi.hoisted(() => ({
  fetchSessionAuthInfoMock: vi.fn(),
}));

vi.mock("@/lib/client/session-auth-info", () => ({
  fetchSessionAuthInfo: fetchSessionAuthInfoMock,
}));

import { AuthProvider, useAuth } from "@/components/auth-context";
import { notifySessionRefreshed } from "@/lib/client/session-events";

function ResourceProbe() {
  const { user } = useAuth();
  return <div data-testid="resources">{user?.resourceIds?.join(",") ?? "none"}</div>;
}

describe("AuthProvider session refreshed", () => {
  it("refetches auth info and updates menu resources immediately on refresh event", async () => {
    fetchSessionAuthInfoMock
      .mockReset()
      .mockResolvedValueOnce({
        userId: "u1",
        username: "admin",
        roleIds: ["r1"],
        permissionIds: ["p1"],
        resourceIds: ["menu.old"],
      })
      .mockResolvedValueOnce({
        userId: "u1",
        username: "admin",
        roleIds: ["r1", "r2"],
        permissionIds: ["p1", "p2"],
        resourceIds: ["menu.new"],
      });

    render(
      <AuthProvider>
        <ResourceProbe />
      </AuthProvider>,
    );

    expect(await screen.findByText("menu.old")).toBeInTheDocument();

    act(() => {
      notifySessionRefreshed();
    });

    expect(await screen.findByText("menu.new")).toBeInTheDocument();
    expect(fetchSessionAuthInfoMock).toHaveBeenCalledTimes(2);
  });
});
