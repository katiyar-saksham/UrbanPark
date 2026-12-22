import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import ErrorMessage from '../components/ErrorMessage'
import Spinner from '../components/Spinner'
import { useAuth } from '../context/AuthContext'
import { getErrorMessage } from '../utils/errors'

export default function Login() {
  const { user, loading: authLoading, login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const from = location.state?.from

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  if (authLoading) {
    return <Spinner />
  }

  if (user) {
    return <Navigate to={from || (user.role === 'OWNER' ? '/owner/listings' : '/search')} replace />
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      const loggedIn = await login(email, password)
      navigate(from || (loggedIn.role === 'OWNER' ? '/owner/listings' : '/search'), { replace: true })
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  const fillDemo = (demoEmail) => {
    setEmail(demoEmail)
    setPassword('Demo@1234')
    setError('')
  }

  return (
    <div className="mx-auto max-w-5xl px-4 py-12 sm:px-6 sm:py-16">
      <div className="grid grid-cols-1 overflow-hidden rounded-2xl border border-[#E4E4E7] bg-white lg:grid-cols-12">
        <div className="flex flex-col justify-between bg-[#0C0C0E] p-8 text-white lg:col-span-5 lg:p-10">
          <div>
            <h1 className="font-display text-4xl leading-tight text-white sm:text-5xl">
              Welcome back
              <span className="block text-[#A1A1AA]">to UrbanPark.</span>
            </h1>
            <p className="mt-4 text-sm leading-relaxed text-[#A1A1AA]">
              Sign in to reserve verified parking bays across Delhi NCR or manage your own listed
              spots and payouts.
            </p>
          </div>

          <div className="mt-10 border-t border-[#27272A] pt-5">
            <p className="text-xs font-medium text-[#A1A1AA]">Quick demo credentials</p>
            <div className="mt-3 flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => fillDemo('driver1@urbanpark.demo')}
                className="rounded-full border border-[#3F3F46] bg-[#18181B] px-3.5 py-1.5 text-xs font-medium text-white transition-colors hover:border-[#E04826]"
              >
                Use demo driver
              </button>
              <button
                type="button"
                onClick={() => fillDemo('owner1@urbanpark.demo')}
                className="rounded-full border border-[#3F3F46] bg-[#18181B] px-3.5 py-1.5 text-xs font-medium text-white transition-colors hover:border-[#E04826]"
              >
                Use demo owner
              </button>
            </div>
          </div>
        </div>

        <div className="p-8 sm:p-10 lg:col-span-7">
          <h2 className="font-display text-3xl text-[#0C0C0E]">Sign in</h2>
          <p className="mt-1 text-sm text-[#52525B]">Enter your email and password to continue.</p>

          <form onSubmit={handleSubmit} className="mt-6 space-y-5">
            <ErrorMessage message={error} />

            <div>
              <label htmlFor="email" className="block text-xs font-semibold tracking-wide text-[#0C0C0E]">
                Email
              </label>
              <input
                id="email"
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3.5 py-2.5 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
                placeholder="you@example.com"
              />
            </div>

            <div>
              <label htmlFor="password" className="block text-xs font-semibold tracking-wide text-[#0C0C0E]">
                Password
              </label>
              <input
                id="password"
                type="password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3.5 py-2.5 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
                placeholder="••••••••"
              />
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="w-full rounded-full bg-[#0C0C0E] px-5 py-3 text-sm font-semibold text-white transition-colors hover:bg-[#E04826] disabled:opacity-60"
            >
              {submitting ? 'Signing in...' : 'Login'}
            </button>
          </form>

          <p className="mt-6 text-center text-sm text-[#52525B]">
            Don&apos;t have an account?{' '}
            <Link to="/register" className="font-semibold text-[#E04826] hover:text-[#C63A1B]">
              Register
            </Link>
          </p>
        </div>
      </div>
    </div>
  )
}
