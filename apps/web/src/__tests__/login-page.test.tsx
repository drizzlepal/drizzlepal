import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { BrowserRouter } from 'react-router-dom'
import LoginPage from '@/app/login/page'

const mockLogin = vi.fn()

vi.mock('@/components/auth-context', () => ({
  useAuth: () => ({
    login: mockLogin,
  }),
}))

vi.mock('next/navigation', () => ({
  useRouter: () => ({
    push: vi.fn(),
  }),
}))

const renderWithRouter = (component: React.ReactElement) => {
  return render(<BrowserRouter>{component}</BrowserRouter>)
}

describe('LoginPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders login form with username and password inputs', () => {
    renderWithRouter(<LoginPage />)
    
    expect(screen.getByPlaceholderText('用户名')).toBeDefined()
    expect(screen.getByPlaceholderText('密码')).toBeDefined()
  })

  it('renders login button', () => {
    renderWithRouter(<LoginPage />)
    
    expect(screen.getByRole('button', { name: '登录' })).toBeDefined()
  })

  it('shows test account information', () => {
    renderWithRouter(<LoginPage />)
    
    expect(screen.getByText('测试账号：')).toBeDefined()
    expect(screen.getByText('admin / admin123')).toBeDefined()
  })

  it('allows typing in username and password fields', async () => {
    const user = userEvent.setup()
    renderWithRouter(<LoginPage />)
    
    const usernameInput = screen.getByPlaceholderText('用户名')
    const passwordInput = screen.getByPlaceholderText('密码')
    
    await user.type(usernameInput, 'testuser')
    await user.type(passwordInput, 'testpass')
    
    expect(usernameInput).toHaveValue('testuser')
    expect(passwordInput).toHaveValue('testpass')
  })

  it('shows loading state during login', async () => {
    const user = userEvent.setup()
    mockLogin.mockImplementation(
      () => new Promise(() => {})
    )
    
    renderWithRouter(<LoginPage />)
    
    const usernameInput = screen.getByPlaceholderText('用户名')
    const passwordInput = screen.getByPlaceholderText('密码')
    const submitButton = screen.getByRole('button', { name: '登录' })
    
    await user.type(usernameInput, 'admin')
    await user.type(passwordInput, 'admin123')
    await user.click(submitButton)
    
    expect(screen.getByRole('button', { name: '登录中...' })).toBeDefined()
  })
})
