import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { renderHook, act, waitFor } from '@testing-library/react'
import { AuthProvider, useAuth } from '@/components/auth-context'
import type { Permission, Role, UserWithRole } from '@/lib/models'

const mockUser = {
  id: '1',
  username: 'admin',
  email: 'admin@example.com',
  password: 'hashed',
  roleId: 'role-1',
  roleName: 'admin',
  status: 'active' as const,
  createdAt: new Date(),
  updatedAt: new Date(),
}

const mockPermissions: Permission[] = [
  { id: 'p1', name: 'user:view', description: 'View users', resource: 'users', action: 'view' },
  { id: 'p2', name: 'user:create', description: 'Create users', resource: 'users', action: 'create' },
]

const mockRole: Role = {
  id: 'role-1',
  name: 'admin',
  description: 'Admin role',
  permissionIds: ['p1', 'p2'],
  createdAt: new Date(),
  updatedAt: new Date(),
}

const mockAuthUser: UserWithRole & { permissions: Permission[] } = {
  ...mockUser,
  permissions: mockPermissions,
}

vi.mock('@/lib/user-api', () => ({
  authenticateUser: vi.fn(),
  fetchPermissions: vi.fn(),
  getRoleById: vi.fn(),
}))

const mockSessionStorage = {
  getItem: vi.fn(),
  setItem: vi.fn(),
  removeItem: vi.fn(),
}

Object.defineProperty(global, 'sessionStorage', {
  value: mockSessionStorage,
})

describe('AuthContext', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mockSessionStorage.getItem.mockReturnValue(null)
  })

  afterEach(() => {
    vi.resetModules()
  })

  it('provides initial loading state', async () => {
    const { result } = renderHook(() => useAuth(), {
      wrapper: AuthProvider,
    })

    await waitFor(() => {
      expect(result.current.isLoading).toBe(false)
    })
  })

  it('loads user from sessionStorage on mount', async () => {
    const storedUser = {
      ...mockAuthUser,
      createdAt: mockAuthUser.createdAt.toISOString(),
      updatedAt: mockAuthUser.updatedAt.toISOString(),
    }
    mockSessionStorage.getItem.mockReturnValue(JSON.stringify(storedUser))

    const { result } = renderHook(() => useAuth(), {
      wrapper: AuthProvider,
    })

    await waitFor(() => {
      expect(result.current.isLoading).toBe(false)
    })

    expect(result.current.user).toBeDefined()
    expect(result.current.user?.username).toBe('admin')
  })

  it('clears sessionStorage when no user in storage', async () => {
    mockSessionStorage.getItem.mockReturnValue(null)

    const { result } = renderHook(() => useAuth(), {
      wrapper: AuthProvider,
    })

    await waitFor(() => {
      expect(result.current.isLoading).toBe(false)
    })

    expect(result.current.user).toBeNull()
    expect(mockSessionStorage.removeItem).toHaveBeenCalled()
  })

  it('performs successful login', async () => {
    const { authenticateUser, fetchPermissions, getRoleById } = await import('@/lib/user-api')
    
    vi.mocked(authenticateUser).mockResolvedValue(mockUser)
    vi.mocked(fetchPermissions).mockResolvedValue(mockPermissions)
    vi.mocked(getRoleById).mockResolvedValue(mockRole)

    const { result } = renderHook(() => useAuth(), {
      wrapper: AuthProvider,
    })

    await waitFor(() => {
      expect(result.current.isLoading).toBe(false)
    })

    let loginResult: boolean = false
    await act(async () => {
      loginResult = await result.current.login('admin', 'admin123')
    })

    expect(loginResult).toBe(true)
    expect(result.current.user).toEqual(mockAuthUser)
    expect(mockSessionStorage.setItem).toHaveBeenCalled()
  })

  it('returns false on failed login', async () => {
    const { authenticateUser } = await import('@/lib/user-api')
    
    vi.mocked(authenticateUser).mockResolvedValue(null as never)

    const { result } = renderHook(() => useAuth(), {
      wrapper: AuthProvider,
    })

    await waitFor(() => {
      expect(result.current.isLoading).toBe(false)
    })

    let loginResult: boolean = true
    await act(async () => {
      loginResult = await result.current.login('wrong', 'credentials')
    })

    expect(loginResult).toBe(false)
    expect(result.current.user).toBeNull()
  })

  it('returns false when role not found', async () => {
    const { authenticateUser, fetchPermissions, getRoleById } = await import('@/lib/user-api')
    
    vi.mocked(authenticateUser).mockResolvedValue(mockUser)
    vi.mocked(fetchPermissions).mockResolvedValue(mockPermissions)
    vi.mocked(getRoleById).mockResolvedValue(null as never)

    const { result } = renderHook(() => useAuth(), {
      wrapper: AuthProvider,
    })

    await waitFor(() => {
      expect(result.current.isLoading).toBe(false)
    })

    let loginResult: boolean = true
    await act(async () => {
      loginResult = await result.current.login('admin', 'admin123')
    })

    expect(loginResult).toBe(false)
  })

  it('logs out user and clears sessionStorage', async () => {
    mockSessionStorage.getItem.mockReturnValue(JSON.stringify(mockAuthUser))

    const { result } = renderHook(() => useAuth(), {
      wrapper: AuthProvider,
    })

    await waitFor(() => {
      expect(result.current.isLoading).toBe(false)
    })

    act(() => {
      result.current.logout()
    })

    expect(result.current.user).toBeNull()
    expect(mockSessionStorage.removeItem).toHaveBeenCalled()
  })

  it('hasPermission returns false when no user', () => {
    mockSessionStorage.getItem.mockReturnValue(null)

    const { result } = renderHook(() => useAuth(), {
      wrapper: AuthProvider,
    })

    expect(result.current.hasPermission('user:view')).toBe(false)
  })

  it('hasPermission returns true for admin user', () => {
    const adminUser = { ...mockAuthUser, roleName: 'admin' }
    mockSessionStorage.getItem.mockReturnValue(JSON.stringify(adminUser))

    const { result } = renderHook(() => useAuth(), {
      wrapper: AuthProvider,
    })

    expect(result.current.hasPermission('anything')).toBe(true)
  })

  it('hasPermission returns true when user has permission', () => {
    mockSessionStorage.getItem.mockReturnValue(JSON.stringify(mockAuthUser))

    const { result } = renderHook(() => useAuth(), {
      wrapper: AuthProvider,
    })

    expect(result.current.hasPermission('user:view')).toBe(true)
  })

  it('hasPermission returns false when user lacks permission', () => {
    const regularUser = {
      ...mockAuthUser,
      roleName: 'user',
      permissions: [mockPermissions[0]],
    }
    mockSessionStorage.getItem.mockReturnValue(JSON.stringify(regularUser))

    const { result } = renderHook(() => useAuth(), {
      wrapper: AuthProvider,
    })

    expect(result.current.hasPermission('user:create')).toBe(false)
  })
})
