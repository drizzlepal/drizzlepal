"use client";

import {
  createContext,
  useContext,
  useState,
  useEffect,
  type ReactNode,
} from "react";
import type { UserWithRole, Permission } from "@/lib/models";

interface AuthUser extends UserWithRole {
  permissions: Permission[];
}

interface AuthContextType {
  user: AuthUser | null;
  isLoading: boolean;
  login: (username: string, password: string) => Promise<boolean>;
  logout: () => void;
  hasPermission: (permission: string) => boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

const STORAGE_KEY = "auth_user";

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  // Load auth state from sessionStorage on mount
  useEffect(() => {
    const stored = sessionStorage.getItem(STORAGE_KEY);
    if (stored) {
      try {
        const parsed = JSON.parse(stored);
        if (parsed && parsed.id && parsed.username) {
          setUser(parsed);
        }
      } catch {
        sessionStorage.removeItem(STORAGE_KEY);
      }
    }
    setIsLoading(false);
  }, []);

  // Save auth state to sessionStorage when user changes
  useEffect(() => {
    if (user) {
      sessionStorage.setItem(STORAGE_KEY, JSON.stringify(user));
    } else {
      sessionStorage.removeItem(STORAGE_KEY);
    }
  }, [user]);

  const login = async (
    username: string,
    password: string,
  ): Promise<boolean> => {
    // Import dynamically to avoid issues with mock data in SSR
    const { authenticateUser, fetchPermissions } =
      await import("@/lib/user-api");

    const authenticatedUser = await authenticateUser(username, password);
    if (!authenticatedUser) {
      return false;
    }

    // Get all permissions
    const permissions = await fetchPermissions();

    // Get role details for permission filtering
    const { getRoleById } = await import("@/lib/user-api");
    const role = await getRoleById(authenticatedUser.roleId);

    if (!role) {
      return false;
    }

    // Filter permissions to only those assigned to the role
    const userPermissions = permissions.filter((p) =>
      role.permissionIds.includes(p.id),
    );

    const authUser: AuthUser = {
      ...authenticatedUser,
      permissions: userPermissions,
    };

    setUser(authUser);
    return true;
  };

  const logout = () => {
    setUser(null);
  };

  const hasPermission = (permissionName: string): boolean => {
    if (!user) return false;
    // Admin has all permissions
    if (user.roleName === "admin") return true;
    return user.permissions.some((p) => p.name === permissionName);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        isLoading,
        login,
        logout,
        hasPermission,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return context;
}
