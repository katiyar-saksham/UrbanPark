import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import ErrorMessage from '../components/ErrorMessage'
import Spinner from '../components/Spinner'
import { useAuth } from '../context/AuthContext'
import { getErrorMessage } from '../utils/errors'

export default function Register() {
  const { user, loading: authLoading, register } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const from = location.state?.from

  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [phone, setPhone] = useState('')
  const [password, setPassword] = useState('')
  const [role, setRole] = useState('DRIVER')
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
      const payload = {
        name,
        email,
        phone: phone.trim() ? phone.trim() : null,
        password,
        role,
      }
      const created = await register(payload)
      navigate(from || (created.role === 'OWNER' ? '/owner/listings' : '/search'), { replace: true })
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="mx-auto max-w-5xl px-4 py-12 sm:px-6 sm:py-16">
      <div className="grid grid-cols-1 overflow-hidden rounded-2xl border border-[#E4E4E7] bg-white lg:grid-cols-12">
        <div className="flex flex-col justify-between bg-[#0C0C0E] p-8 text-white lg:col-span-5 lg:p-10">
          <div>
            <h1 className="font-display text-4xl leading-tight text-white sm:text-5xl">
              Join UrbanPark
              <span className="block text-[#A1A1AA]">in under a minute.</span>
            </h1>
            <p className="mt-4 text-sm leading-relaxed text-[#A1A1AA]">
              Choose whether you are looking to book hourly city parking or list your unused
              driveway or stilt bay.
            </p>
          </div>

          <div className="mt-10 border-t border-[#27272A] pt-5 text-xs text-[#A1A1AA]">
            Instant access &middot; No hidden fees
          </div>
        </div>

        <div className="p-8 sm:p-10 lg:col-span-7">
          <h2 className="font-display text-3xl text-[#0C0C0E]">Create your account</h2>

          <form onSubmit={handleSubmit} className="mt-6 space-y-4">
            <ErrorMessage message={error} />

            <div>
              <label htmlFor="name" className="block text-xs font-semibold tracking-wide text-[#0C0C0E]">
                Full name
              </label>
              <input
                id="name"
                type="text"
                required
                maxLength={100}
                value={name}
                onChange={(e) => setName(e.target.value)}
                className="mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3.5 py-2.5 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
                placeholder="Amit Verma"
              />
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="email" className="block text-xs font-semibold tracking-wide text-[#0C0C0E]">
                  Email
                </label>
                <input
                  id="email"
                  type="email"
                  required
                  maxLength={150}
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className="mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3.5 py-2.5 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
                  placeholder="you@example.com"
                />
              </div>

              <div>
                <label htmlFor="phone" className="block text-xs font-semibold tracking-wide text-[#0C0C0E]">
                  Phone (optional)
                </label>
                <input
                  id="phone"
                  type="tel"
                  maxLength={15}
                  value={phone}
                  onChange={(e) => setPhone(e.target.value)}
                  className="mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3.5 py-2.5 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
                  placeholder="9876543210"
                />
              </div>
            </div>

            <div>
              <label htmlFor="password" className="block text-xs font-semibold tracking-wide text-[#0C0C0E]">
                Password
              </label>
              <input
                id="password"
                type="password"
                required
                minLength={8}
                maxLength={72}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3.5 py-2.5 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
                placeholder="At least 8 characters"
              />
            </div>

            <div>
              <span className="block text-xs font-semibold tracking-wide text-[#0C0C0E]">Role</span>
              <div className="mt-2 grid grid-cols-2 gap-3">
                <button
                  type="button"
                  onClick={() => setRole('DRIVER')}
                  className={`rounded-xl border px-3.5 py-3 text-sm font-medium transition-colors ${role === 'DRIVER'
                    ? 'border-[#0C0C0E] bg-[#0C0C0E] text-white'
                    : 'border-[#D4D4D8] bg-[#FAFAF8] text-[#0C0C0E] hover:border-[#0C0C0E]'
                    }`}
                >
                  I want to park
                </button>
                <button
                  type="button"
                  onClick={() => setRole('OWNER')}
                  className={`rounded-xl border px-3.5 py-3 text-sm font-medium transition-colors ${role === 'OWNER'
                    ? 'border-[#0C0C0E] bg-[#0C0C0E] text-white'
                    : 'border-[#D4D4D8] bg-[#FAFAF8] text-[#0C0C0E] hover:border-[#0C0C0E]'
                    }`}
                >
                  I want to list my spot
                </button>
              </div>
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="mt-2 w-full rounded-full bg-[#E04826] px-5 py-3 text-sm font-semibold text-white transition-colors hover:bg-[#C63A1B] disabled:opacity-60"
            >
              {submitting ? 'Creating account...' : 'Register'}
            </button>
          </form>

          <p className="mt-6 text-center text-sm text-[#52525B]">
            Already have an account?{' '}
            <Link to="/login" className="font-semibold text-[#E04826] hover:text-[#C63A1B]">
              Login
            </Link>
          </p>
        </div>
      </div>
    </div>
  )
}
