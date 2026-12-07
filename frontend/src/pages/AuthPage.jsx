import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { ErrorMessage, SuccessMessage } from '../components/Message'
import { useToast } from '../components/ToastProvider'
import { useAuth } from '../context/AuthContext'
import { useRequestState } from '../hooks/useRequestState'
import { api, getErrorMessage } from '../lib/api'
import { loginSchema, registerSchema, validateForm } from '../lib/validation'

const registerDefaults = {
  email: '',
  password: '',
  role: 'JOB_SEEKER',
}

const loginTracks = [
  { key: 'candidate', label: 'Candidate', expectedRole: 'JOB_SEEKER' },
  { key: 'employer', label: 'Employer', expectedRole: 'RECRUITER' },
  { key: 'admin', label: 'Admin', expectedRole: 'ADMIN' },
]

function resolveDestination(role) {
  if (role === 'JOB_SEEKER') return '/applications'
  if (role === 'RECRUITER') return '/jobs'
  return '/'
}

function ModeToggle({ mode, allowSelfRegister, onSelectMode }) {
  if (!allowSelfRegister) return null

  return (
    <div className="choice-group mb-5" role="group" aria-label="Account actions">
      <button
        type="button"
        onClick={() => onSelectMode('login')}
        aria-pressed={mode === 'login'}
        className="choice-option flex-1"
      >
        Sign in
      </button>
      <button
        type="button"
        onClick={() => onSelectMode('register')}
        aria-pressed={mode === 'register'}
        className="choice-option flex-1"
      >
        Create account
      </button>
    </div>
  )
}

function LoginForm({
  loading,
  loginTrack,
  loginData,
  selectedTrack,
  fieldErrors,
  onChangeTrack,
  onChangeEmail,
  onChangePassword,
  onSubmit,
  onRefreshToken,
  onForgotPassword,
}) {
  return (
    <form className="mt-4 grid gap-3" onSubmit={onSubmit}>
      <fieldset>
        <legend className="field-label">Account type</legend>
        <div className="choice-group">
          {loginTracks.map((track) => (
            <button
              key={track.key}
              type="button"
              onClick={() => onChangeTrack(track.key)}
              aria-pressed={loginTrack === track.key}
              aria-label={`${track.label} Login`}
              className="choice-option flex-1"
            >
              {track.label}
            </button>
          ))}
        </div>
      </fieldset>

      <label>
        <span className="field-label">Email address</span>
        <input
          className="input"
          placeholder="you@example.com"
          type="email"
          autoComplete="email"
          required
          value={loginData.email}
          onChange={(event) => onChangeEmail(event.target.value)}
        />
      </label>
      {fieldErrors.email ? <p className="text-xs font-semibold text-rose-700">{fieldErrors.email}</p> : null}
      <label>
        <span className="field-label">Password</span>
        <input
          className="input"
          type="password"
          autoComplete="current-password"
          required
          value={loginData.password}
          onChange={(event) => onChangePassword(event.target.value)}
        />
      </label>
      {fieldErrors.password ? <p className="text-xs font-semibold text-rose-700">{fieldErrors.password}</p> : null}
      <button
        type="button"
        onClick={onForgotPassword}
        className="justify-self-end text-sm font-semibold text-indigo-600 hover:underline"
      >
        Forgot password?
      </button>
      <button
        type="submit"
        disabled={loading}
        className="btn btn-primary"
      >
        {loading ? 'Signing in...' : `Sign in as ${selectedTrack.label}`}
      </button>
      <button
        type="button"
        onClick={onRefreshToken}
        className="justify-self-center py-1 text-sm text-slate-600 hover:underline"
      >
        Restore existing session
      </button>
    </form>
  )
}

function ResetPasswordForm({ onDone }) {
  const [step, setStep] = useState('request')
  const [email, setEmail] = useState('')
  const [token, setToken] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const { loading, error, success, setError, run } = useRequestState()

  async function onRequestReset(event) {
    event.preventDefault()
    try {
      await run(() => api.post('/api/auth/password-reset/request', { email }), {
        successMessage: 'If an account matches, check your inbox for a reset code.',
      })
      setStep('confirm')
    } catch {
      // Request-state hook already surfaces the error.
    }
  }

  async function onConfirmReset(event) {
    event.preventDefault()
    setError('')
    if (newPassword !== confirmPassword) {
      setError('New password and confirmation do not match')
      return
    }
    try {
      await run(() => api.post('/api/auth/password-reset/confirm', { token, newPassword }), {
        successMessage: 'Password reset. You can sign in with your new password now.',
      })
      setToken('')
      setNewPassword('')
      setConfirmPassword('')
    } catch {
      // Request-state hook already surfaces the error.
    }
  }

  return (
    <div className="mt-4 grid gap-3">
      <ErrorMessage text={error} />
      <SuccessMessage text={success} />

      {step === 'request' ? (
        <form className="grid gap-3" onSubmit={onRequestReset}>
          <input
            className="input"
            aria-label="Account email"
            placeholder="Email address"
            type="email"
            autoComplete="email"
            required
            value={email}
            onChange={(event) => setEmail(event.target.value)}
          />
          <button type="submit" disabled={loading} className="btn btn-primary">
            {loading ? 'Requesting…' : 'Email a reset code'}
          </button>
          <button type="button" onClick={() => setStep('confirm')} className="btn btn-secondary btn-sm">
            I already have a reset token
          </button>
        </form>
      ) : (
        <form className="grid gap-3" onSubmit={onConfirmReset}>
          <p className="field-hint">Enter the code from your password reset email.</p>
          <input
            className="input"
            aria-label="Reset token"
            placeholder="Reset token"
            required
            value={token}
            onChange={(event) => setToken(event.target.value)}
          />
          <input
            className="input"
            aria-label="New password"
            placeholder="New password"
            type="password"
            autoComplete="new-password"
            required
            value={newPassword}
            onChange={(event) => setNewPassword(event.target.value)}
          />
          <input
            className="input"
            aria-label="Confirm new password"
            placeholder="Confirm new password"
            type="password"
            autoComplete="new-password"
            required
            value={confirmPassword}
            onChange={(event) => setConfirmPassword(event.target.value)}
          />
          <button type="submit" disabled={loading} className="btn btn-primary">
            {loading ? 'Resetting...' : 'Reset password'}
          </button>
          <button type="button" onClick={() => setStep('request')} className="btn btn-secondary btn-sm">
            Back
          </button>
        </form>
      )}

      <button type="button" onClick={onDone} className="text-xs font-semibold text-slate-500 hover:underline">
        &larr; Back to sign in
      </button>
    </div>
  )
}

function RegisterForm({ loading, registerData, fieldErrors, onChangeRegister, onSubmit }) {
  return (
    <form className="mt-4 grid gap-3" onSubmit={onSubmit}>
      <label>
        <span className="field-label">Email address</span>
        <input
          className="input"
          placeholder="you@example.com"
          type="email"
          autoComplete="email"
          required
          value={registerData.email}
          onChange={(event) => onChangeRegister({ email: event.target.value })}
        />
      </label>
      {fieldErrors.email ? <p className="text-xs font-semibold text-rose-700">{fieldErrors.email}</p> : null}
      <label>
        <span className="field-label">Password</span>
        <input
          className="input"
          type="password"
          autoComplete="new-password"
          required
          value={registerData.password}
          onChange={(event) => onChangeRegister({ password: event.target.value })}
        />
      </label>
      {fieldErrors.password ? <p className="text-xs font-semibold text-rose-700">{fieldErrors.password}</p> : null}
      <label>
        <span className="field-label">Account type</span>
        <select
          className="input"
          value={registerData.role}
          onChange={(event) => onChangeRegister({ role: event.target.value })}
        >
          <option value="JOB_SEEKER">Candidate</option>
          <option value="RECRUITER">Employer</option>
        </select>
      </label>
      {fieldErrors.role ? <p className="text-xs font-semibold text-rose-700">{fieldErrors.role}</p> : null}
      <button
        type="submit"
        disabled={loading}
        className="btn btn-primary"
      >
        {loading ? 'Creating account...' : 'Create account'}
      </button>
    </form>
  )
}

function RegisterAssist({ onRegisterAsCandidate, onRegisterAsEmployer }) {
  return (
    <div className="mt-4 rounded-xl border border-sky-200 bg-sky-50 p-3">
      <p className="text-sm font-semibold text-sky-900">Email not found in system</p>
      <p className="mt-1 text-xs text-sky-700">
        You can create a new account as Candidate or Employer.
      </p>
      <div className="mt-3 flex flex-wrap gap-2">
        <button
          type="button"
          onClick={onRegisterAsCandidate}
          className="btn btn-dark btn-sm"
        >
          Register as Candidate
        </button>
        <button
          type="button"
          onClick={onRegisterAsEmployer}
          className="btn btn-secondary btn-sm"
        >
          Register as Employer
        </button>
      </div>
    </div>
  )
}

export default function AuthPage() {
  const { login, register, refreshAccessToken } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const allowSelfRegister = import.meta.env.VITE_ALLOW_SELF_REGISTER === 'true'

  const [mode, setMode] = useState('login')
  const [showResetFlow, setShowResetFlow] = useState(false)
  const [loginTrack, setLoginTrack] = useState('candidate')
  const [loginData, setLoginData] = useState({ email: '', password: '' })
  const [registerData, setRegisterData] = useState(registerDefaults)
  const [showRegisterAssist, setShowRegisterAssist] = useState(false)
  const [fieldErrors, setFieldErrors] = useState({})
  const { loading, error, success, run } = useRequestState()

  const selectedTrack = loginTracks.find((item) => item.key === loginTrack) || loginTracks[0]

  function handleLoginEmailChange(value) {
    setLoginData((prev) => ({ ...prev, email: value }))
  }

  function handleLoginPasswordChange(value) {
    setLoginData((prev) => ({ ...prev, password: value }))
  }

  function handleRegisterChange(changes) {
    setRegisterData((prev) => ({ ...prev, ...changes }))
  }

  async function onLogin(event) {
    event.preventDefault()
    setFieldErrors({})

    const validation = validateForm(loginSchema, loginData)
    if (!validation.ok) {
      setFieldErrors(validation.fieldErrors)
      return
    }

    try {
      const authData = await run(() => login(loginData), {
        successMessage: `${selectedTrack.label} login successful`,
      })
      setShowRegisterAssist(false)

      if (authData?.role && authData.role !== selectedTrack.expectedRole) {
        showToast(
          `Signed in as ${authData.role}, not ${selectedTrack.expectedRole}. Redirect adjusted.`,
          'warning',
          4200,
        )
      }

      const destination = resolveDestination(authData?.role)

      navigate(destination)
    } catch (err) {
      const message = getErrorMessage(err).toLowerCase()
      setShowRegisterAssist(message.includes('user not found') || message.includes('not found'))
    }
  }

  async function onRegister(event) {
    event.preventDefault()
    setFieldErrors({})

    const validation = validateForm(registerSchema, registerData)
    if (!validation.ok) {
      setFieldErrors(validation.fieldErrors)
      return
    }

    try {
      await run(() => register(registerData), {
        successMessage: 'Registration successful',
      })
      setShowRegisterAssist(false)
      navigate('/')
    } catch {
      // Request-state hook already handles error state and toasts.
    }
  }

  function beginRegister(role) {
    setMode('register')
    setRegisterData((prev) => ({
      ...prev,
      email: loginData.email || prev.email,
      role,
    }))
  }

  async function onRefreshToken() {
    try {
      await run(() => refreshAccessToken(), {
        successMessage: 'Access token refreshed',
      })
      navigate('/')
    } catch {
      // Request-state hook already handles error state and toasts.
    }
  }

  return (
    <div className="mx-auto max-w-md sm:pt-8">
      <div className="mb-6 text-center">
        <h1 className="page-title">
          {showResetFlow ? 'Reset your password' : mode === 'register' ? 'Create your account' : 'Welcome back'}
        </h1>
        {!showResetFlow && mode === 'login' ? (
          <p className="mt-2 text-sm text-slate-600">Sign in to TalentFlow.</p>
        ) : null}
      </div>

      <div className="card p-5 sm:p-7">
        {showResetFlow ? (
          <ResetPasswordForm onDone={() => setShowResetFlow(false)} />
        ) : (
          <>
            <ModeToggle mode={mode} allowSelfRegister={allowSelfRegister} onSelectMode={setMode} />

            <ErrorMessage text={error} />
            <SuccessMessage text={success} />

            {mode === 'login' || !allowSelfRegister ? (
              <LoginForm
                loading={loading}
                loginTrack={loginTrack}
                loginData={loginData}
                selectedTrack={selectedTrack}
                fieldErrors={fieldErrors}
                onChangeTrack={setLoginTrack}
                onChangeEmail={handleLoginEmailChange}
                onChangePassword={handleLoginPasswordChange}
                onSubmit={onLogin}
                onRefreshToken={onRefreshToken}
                onForgotPassword={() => setShowResetFlow(true)}
              />
            ) : (
              <RegisterForm
                loading={loading}
                registerData={registerData}
                fieldErrors={fieldErrors}
                onChangeRegister={handleRegisterChange}
                onSubmit={onRegister}
              />
            )}

            {allowSelfRegister && mode === 'login' && showRegisterAssist ? (
              <RegisterAssist
                onRegisterAsCandidate={() => beginRegister('JOB_SEEKER')}
                onRegisterAsEmployer={() => beginRegister('RECRUITER')}
              />
            ) : null}

            {!allowSelfRegister ? (
              <p className="mt-4 text-center text-sm text-slate-600">
                This portal is restricted. Use organization-provided credentials.
              </p>
            ) : null}
          </>
        )}
      </div>
    </div>
  )
}
