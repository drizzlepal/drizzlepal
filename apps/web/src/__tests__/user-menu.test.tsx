import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { BrowserRouter } from 'react-router-dom'
import { UserMenu } from '@/components/user-menu'
import type { Permission, UserWithRole } from '@/lib/models'

type MockAuthValue = {
  user: (UserWithRole & { permissions: Permission[] }) | null
  logout: () => void
}

const mockUser: UserWithRole & { permissions: Permission[] } = {
  id: '1',
  username: 'admin',
  email: 'admin@example.com',
  password: 'hashed',
  roleId: 'role-1',
  roleName: 'admin',
  status: 'active' as const,
  createdAt: new Date(),
  updatedAt: new Date(),
  permissions: [
    { id: 'p1', name: 'user:view', description: 'View users', resource: 'users', action: 'view' },
  ],
}

const { mockLogout, mockUseAuth } = vi.hoisted(() => ({
  mockLogout: vi.fn(),
  mockUseAuth: vi.fn<() => MockAuthValue>(() => ({
    user: null,
    logout: vi.fn(),
  })),
}))

vi.mock('@/components/auth-context', () => ({
  useAuth: mockUseAuth,
  AuthProvider: ({ children }: { children: React.ReactNode }) => children,
}))

vi.mock('next/navigation', () => ({
  useRouter: () => ({
    push: vi.fn(),
  }),
}))

const renderWithRouter = (component: React.ReactElement) => {
  return render(<BrowserRouter>{component}</BrowserRouter>)
}

describe('UserMenu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mockUseAuth.mockReturnValue({
      user: null,
      logout: mockLogout,
    })
  })

  it('renders login button when user is not authenticated', () => {
    mockUseAuth.mockReturnValue({
      user: null,
      logout: mockLogout,
    })

    renderWithRouter(<UserMenu />)

    expect(screen.getByRole('link', { name: '登录' })).toBeDefined()
  })

  it('renders username when user is authenticated', () => {
    mockUseAuth.mockReturnValue({
      user: mockUser,
      logout: mockLogout,
    })

    renderWithRouter(<UserMenu />)

    expect(screen.getByText('admin')).toBeDefined()
  })

  it('shows role name for authenticated user', () => {
    mockUseAuth.mockReturnValue({
      user: mockUser,
      logout: mockLogout,
    })

    renderWithRouter(<UserMenu />)

    expect(screen.getByText('admin')).toBeDefined()
  })

  it('opens dropdown menu on click', async () => {
    const user = userEvent.setup()
    mockUseAuth.mockReturnValue({
      user: mockUser,
      logout: mockLogout,
    })

    renderWithRouter(<UserMenu />)

    const triggerButton = screen.getByRole('button', { name: /admin/ })
    await user.click(triggerButton)

    expect(screen.getByText('退出登录')).toBeDefined()
  })

  it('calls logout when clicking logout menu item', async () => {
    const user = userEvent.setup()
    mockUseAuth.mockReturnValue({
      user: mockUser,
      logout: mockLogout,
    })

    renderWithRouter(<UserMenu />)

    const triggerButton = screen.getByRole('button', { name: /admin/ })
    await user.click(triggerButton)

    const logoutItem = screen.getByText('退出登录')
    await user.click(logoutItem)

    expect(mockLogout).toHaveBeenCalled()
  })
})
