// @vitest-environment jsdom
import '@testing-library/jest-dom/vitest'
import { cleanup, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import App from './App'

const candidatesPage = (content = []) => ({
  content,
  number: 0,
  totalPages: content.length ? 1 : 0,
  totalElements: content.length,
})

const candidate = {
  id: 42,
  firstName: 'Aarav',
  lastName: 'Sharma',
  email: 'aarav@example.com',
  phone: '9876543210',
  location: 'Hyderabad',
  currentTitle: 'Software Engineer',
  yearsOfExperience: 7,
  skills: ['Java', 'Spring Boot'],
  createdAt: '2026-12-20T10:00:00Z',
  updatedAt: '2026-12-20T10:00:00Z',
}

function jsonResponse(body, status = 200) {
  return { ok: status >= 200 && status < 300, status, json: async () => body }
}

function signInLocally() {
  sessionStorage.setItem('candidate-portal-session', JSON.stringify({
    username: 'interviewer',
    accessToken: 'test-token',
  }))
}

describe('Candidate Portal frontend', () => {
  beforeEach(() => {
    sessionStorage.clear()
    vi.stubGlobal('fetch', vi.fn())
  })

  afterEach(() => {
    cleanup()
    vi.unstubAllGlobals()
  })

  it('registers and loads the authenticated candidate directory', async () => {
    const user = userEvent.setup()
    fetch.mockResolvedValueOnce(jsonResponse({ username: 'newuser', accessToken: 'issued-token' }))
      .mockResolvedValueOnce(jsonResponse(candidatesPage([])))
    render(<App />)

    await user.click(screen.getAllByRole('button', { name: 'Create account' })[0])
    await user.type(screen.getByLabelText('Username'), 'newuser')
    await user.type(screen.getByLabelText('Password'), 'a-secure-password')
    await user.click(screen.getAllByRole('button', { name: 'Create account' })[1])

    expect(await screen.findByRole('heading', { name: /newuser/ })).toBeInTheDocument()
    expect(fetch).toHaveBeenNthCalledWith(1, expect.stringContaining('/api/auth/register'), expect.objectContaining({ method: 'POST' }))
    expect(fetch).toHaveBeenNthCalledWith(2, expect.stringContaining('sort=newest'), expect.objectContaining({
      headers: expect.objectContaining({ Authorization: 'Bearer issued-token' }),
    }))
  })

  it('shows a clear error when login fails', async () => {
    const user = userEvent.setup()
    fetch.mockResolvedValueOnce(jsonResponse({ message: 'Invalid username or password' }, 401))
    render(<App />)

    await user.type(screen.getByLabelText('Username'), 'unknown')
    await user.type(screen.getByLabelText('Password'), 'wrong-password')
    await user.click(screen.getByRole('button', { name: /Sign in to workspace/ }))

    expect(await screen.findByText('Invalid username or password')).toBeInTheDocument()
  })

  it('submits combined search filters and requests the selected sort order', async () => {
    const user = userEvent.setup()
    signInLocally()
    fetch.mockResolvedValue(jsonResponse(candidatesPage([candidate])))
    render(<App />)
    await screen.findByText('aarav@example.com')

    await user.type(screen.getByPlaceholderText('Name, email, title or location'), 'Aarav')
    await user.type(screen.getByPlaceholderText('Location'), 'Hyderabad')
    await user.type(screen.getByPlaceholderText('Current title'), 'Engineer')
    await user.type(screen.getByPlaceholderText('Exact skill'), 'Java')
    await user.type(screen.getByLabelText('Minimum experience'), '5')
    await user.selectOptions(screen.getByLabelText('Sort candidates'), 'name')
    await user.click(screen.getByRole('button', { name: /Search/ }))

    await waitFor(() => {
      const urls = fetch.mock.calls.map(([url]) => new URL(url))
      expect(urls.some((url) => url.searchParams.get('query') === 'Aarav'
        && url.searchParams.get('location') === 'Hyderabad'
        && url.searchParams.get('currentTitle') === 'Engineer'
        && url.searchParams.get('skill') === 'Java'
        && url.searchParams.get('minExperience') === '5'
        && url.searchParams.get('sort') === 'name')).toBe(true)
    })
    expect(await screen.findByText('Aarav Sharma')).toBeInTheDocument()
  })

  it('creates a candidate and refreshes the directory', async () => {
    const user = userEvent.setup()
    signInLocally()
    fetch.mockResolvedValueOnce(jsonResponse(candidatesPage([])))
      .mockResolvedValueOnce(jsonResponse(candidate, 201))
      .mockResolvedValueOnce(jsonResponse(candidatesPage([candidate])))
    render(<App />)
    await screen.findByText('No candidates found')

    await user.click(screen.getAllByRole('button', { name: /Add candidate/ })[0])
    await user.type(screen.getByLabelText('First name *'), 'Aarav')
    await user.type(screen.getByLabelText('Last name *'), 'Sharma')
    await user.type(screen.getByLabelText('Email address *'), 'aarav@example.com')
    await user.type(screen.getByLabelText('Phone number *'), '9876543210')
    await user.type(screen.getByLabelText('Current title'), 'Software Engineer')
    await user.type(screen.getByLabelText('Location'), 'Hyderabad')
    await user.type(screen.getByLabelText('Years of experience'), '7')
    await user.type(screen.getByLabelText(/Skills/), 'Java, Spring Boot')
    await user.click(screen.getAllByRole('button', { name: /Add candidate/ }).at(-1))

    expect(await screen.findByText('Candidate added')).toBeInTheDocument()
    expect(await screen.findByText('aarav@example.com')).toBeInTheDocument()
    expect(fetch).toHaveBeenNthCalledWith(2, expect.stringContaining('/api/candidates'), expect.objectContaining({ method: 'POST' }))
  })

  it('shows an API error when the candidate directory cannot load', async () => {
    signInLocally()
    fetch.mockResolvedValueOnce(jsonResponse({ message: 'Candidate service unavailable' }, 500))
    render(<App />)

    expect(await screen.findByText('Candidate service unavailable')).toBeInTheDocument()
  })
})
