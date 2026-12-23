import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import apiClient from '../../api/client'
import ErrorMessage from '../../components/ErrorMessage'
import Spinner from '../../components/Spinner'
import { getErrorMessage } from '../../utils/errors'
import { formatPrice } from '../../utils/format'

const STATUS_BREAKDOWN = [
  { key: 'pendingCount', label: 'Pending', barClass: 'bg-amber-400' },
  { key: 'confirmedCount', label: 'Confirmed', barClass: 'bg-blue-500' },
  { key: 'checkedInCount', label: 'Checked in', barClass: 'bg-indigo-500' },
  { key: 'completedCount', label: 'Completed', barClass: 'bg-green-600' },
  { key: 'cancelledCount', label: 'Cancelled', barClass: 'bg-zinc-400' },
]

export default function Earnings() {
  const [earnings, setEarnings] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const loadEarnings = useCallback(() => {
    setLoading(true)
    setError('')
    apiClient
      .get('/api/owner/earnings')
      .then((res) => {
        setEarnings(res.data)
      })
      .catch((err) => {
        setError(getErrorMessage(err))
      })
      .finally(() => {
        setLoading(false)
      })
  }, [])

  useEffect(() => {
    loadEarnings()
  }, [loadEarnings])

  return (
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6 sm:py-10">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#E4E4E7] pb-5">
        <div>
          <h1 className="font-display text-4xl text-[#0C0C0E]">Earnings</h1>
          <p className="mt-1 text-sm text-[#52525B]">
            Revenue summary across your parking spots (calculated from completed &amp; demo-paid
            bookings; payments are simulated).
          </p>
        </div>
        <button
          type="button"
          onClick={loadEarnings}
          disabled={loading}
          className="rounded-full border border-[#D4D4D8] bg-white px-4 py-2 text-xs font-semibold text-[#0C0C0E] transition-colors hover:border-[#0C0C0E] disabled:opacity-60"
        >
          Refresh
        </button>
      </div>

      <div className="mt-6">
        {loading && <Spinner label="Loading earnings..." />}

        {!loading && error && <ErrorMessage message={error} />}

        {!loading && !error && earnings && (
          <div className="space-y-6">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              <div className="rounded-2xl border border-[#E4E4E7] bg-white p-6">
                <p className="text-xs font-semibold uppercase tracking-wider text-[#52525B]">
                  Gross Earnings
                </p>
                <p className="mt-2 tabular-nums text-3xl font-bold text-[#0C0C0E]">
                  {formatPrice(earnings.grossEarnings)}
                </p>
                <p className="mt-1 text-xs text-[#52525B]">Before platform fee</p>
              </div>

              <div className="rounded-2xl border border-[#E4E4E7] bg-white p-6">
                <p className="text-xs font-semibold uppercase tracking-wider text-[#52525B]">
                  Platform Fee (10%)
                </p>
                <p className="mt-2 tabular-nums text-3xl font-bold text-[#52525B]">
                  {formatPrice(earnings.platformFee)}
                </p>
                <p className="mt-1 text-xs text-[#52525B]">UrbanPark service commission</p>
              </div>

              <div className="rounded-2xl border border-[#0C0C0E] bg-[#0C0C0E] p-6 text-white">
                <p className="text-xs font-semibold uppercase tracking-wider text-[#A1A1AA]">
                  Net Earnings
                </p>
                <p className="mt-2 tabular-nums text-3xl font-bold text-white">
                  {formatPrice(earnings.netEarnings)}
                </p>
                <p className="mt-1 text-xs text-[#A1A1AA]">Your take-home payout</p>
              </div>
            </div>

            <div className="rounded-2xl border border-[#E4E4E7] bg-white p-6">
              <div className="flex flex-wrap items-baseline justify-between gap-2">
                <h2 className="font-display text-2xl text-[#0C0C0E]">Booking Breakdown</h2>
                <p className="tabular-nums text-sm font-semibold text-[#0C0C0E]">
                  Total bookings: {earnings.totalBookings}
                </p>
              </div>

              {earnings.totalBookings === 0 ? (
                <div className="mt-6 rounded-xl border border-dashed border-[#D4D4D8] bg-[#FAFAF8] p-6 text-center">
                  <p className="text-sm text-[#52525B]">
                    No bookings recorded across your listings yet.
                  </p>
                  <Link
                    to="/owner/listings"
                    className="mt-4 inline-block rounded-full bg-[#E04826] px-5 py-2 text-xs font-semibold text-white transition-colors hover:bg-[#C63A1B]"
                  >
                    Review my listings
                  </Link>
                </div>
              ) : (
                <div className="mt-5 space-y-4">
                  {STATUS_BREAKDOWN.map(({ key, label, barClass }) => {
                    const count = earnings[key] || 0
                    const pct = Math.round((count / earnings.totalBookings) * 100)
                    return (
                      <div key={key}>
                        <div className="flex items-center justify-between text-xs font-medium">
                          <span className="text-[#0C0C0E]">{label}</span>
                          <span className="tabular-nums text-[#52525B]">
                            {count} ({pct}%)
                          </span>
                        </div>
                        <div className="mt-1.5 h-2 w-full overflow-hidden rounded-full bg-[#F4F4F5]">
                          <div
                            className={`h-full rounded-full transition-all ${barClass}`}
                            style={{ width: `${pct}%` }}
                          />
                        </div>
                      </div>
                    )
                  })}
                </div>
              )}
            </div>

            <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#E4E4E7] bg-white px-6 py-4">
              <p className="text-sm text-[#52525B]">
                Want to confirm pending reservations or complete active stays?
              </p>
              <Link
                to="/owner/bookings"
                className="rounded-full bg-[#0C0C0E] px-5 py-2 text-xs font-semibold text-white transition-colors hover:bg-[#E04826]"
              >
                Go to Owner Bookings
              </Link>
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
