import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

const { useAuthMock, replaceMock } = vi.hoisted(() => ({
  useAuthMock: vi.fn(),
  replaceMock: vi.fn(),
}));

vi.mock("@/components/auth-context", () => ({
  useAuth: useAuthMock,
}));

vi.mock("next/navigation", () => ({
  useRouter: () => ({
    replace: replaceMock,
    push: vi.fn(),
    prefetch: vi.fn(),
    back: vi.fn(),
  }),
  usePathname: () => "/auth",
  unstable_rethrow: () => {},
}));

import AuthCenterIndexPage from "@/app/(dashboard)/auth/page";

function authState(overrides: {
  hydrated?: boolean;
  resourceIds?: string[] | undefined;
  user?: unknown;
} = {}) {
  const user =
    overrides.user !== undefined
      ? overrides.user
      : overrides.resourceIds === undefined
        ? null
        : {
            userId: "u1",
            username: "admin",
            resourceIds: overrides.resourceIds,
          };
  return {
    user,
    hydrated: overrides.hydrated ?? true,
    login: vi.fn(),
    logout: vi.fn(),
    logoutAllSessions: vi.fn(),
  };
}

describe("AuthCenterIndexPage", () => {
  beforeEach(() => {
    useAuthMock.mockReset();
    replaceMock.mockReset();
  });

  it("shows loading and does not navigate before auth info and resourceIds are ready", () => {
    useAuthMock.mockReturnValue(authState({ hydrated: false }));
    const { rerender } = render(<AuthCenterIndexPage />);

    expect(screen.getByRole("status")).toBeInTheDocument();
    expect(replaceMock).not.toHaveBeenCalled();

    useAuthMock.mockReturnValue(authState({ hydrated: true, resourceIds: undefined }));
    rerender(<AuthCenterIndexPage />);

    expect(screen.getByRole("status")).toBeInTheDocument();
    expect(replaceMock).not.toHaveBeenCalled();
  });

  it("redirects to the first authorized auth submenu and only once", () => {
    useAuthMock.mockReturnValue(
      authState({
        resourceIds: ["menu.auth", "menu.admin.logs", "menu.admin.roles"],
      }),
    );
    const { rerender } = render(<AuthCenterIndexPage />);

    expect(replaceMock).toHaveBeenCalledTimes(1);
    expect(replaceMock).toHaveBeenCalledWith("/auth/roles");

    rerender(<AuthCenterIndexPage />);

    expect(replaceMock).toHaveBeenCalledTimes(1);
  });

  it("redirects to overview when it is the only authorized auth submenu", () => {
    useAuthMock.mockReturnValue(
      authState({ resourceIds: ["menu.auth", "menu.admin.overview"] }),
    );

    render(<AuthCenterIndexPage />);

    expect(replaceMock).toHaveBeenCalledWith("/overview");
  });

  it("waits for auth info before redirecting with loaded resourceIds", () => {
    useAuthMock.mockReturnValue(authState({ hydrated: false }));
    const { rerender } = render(<AuthCenterIndexPage />);
    expect(replaceMock).not.toHaveBeenCalled();

    useAuthMock.mockReturnValue(
      authState({ resourceIds: ["menu.auth", "menu.admin.logs"] }),
    );
    rerender(<AuthCenterIndexPage />);

    expect(replaceMock).toHaveBeenCalledWith("/auth/logs");
  });

  it("resolves the default route from refreshed resourceIds on the next /auth visit", () => {
    useAuthMock.mockReturnValue(
      authState({ resourceIds: ["menu.auth", "menu.admin.users"] }),
    );
    const firstVisit = render(<AuthCenterIndexPage />);
    expect(replaceMock).toHaveBeenCalledWith("/auth/users");

    firstVisit.unmount();
    replaceMock.mockReset();
    useAuthMock.mockReturnValue(
      authState({ resourceIds: ["menu.auth", "menu.admin.logs"] }),
    );

    render(<AuthCenterIndexPage />);

    expect(replaceMock).toHaveBeenCalledWith("/auth/logs");
  });

  it("shows an empty state on /auth when no auth submenu is authorized", () => {
    useAuthMock.mockReturnValue(authState({ resourceIds: ["menu.auth"] }));

    render(<AuthCenterIndexPage />);

    expect(
      screen.getByText("暂无可访问的认证中心菜单"),
    ).toBeInTheDocument();
    expect(replaceMock).not.toHaveBeenCalled();
  });
});
