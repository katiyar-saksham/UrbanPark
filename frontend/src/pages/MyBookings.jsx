import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import apiClient from '../api/client'
import ConfirmDialog from '../components/ConfirmDialog'
import ErrorMessage from '../components/ErrorMessage'
import Spinner from '../components/Spinner'
import StatusBadge from '../components/StatusBadge'
import { getErrorMessage } from '../utils/errors'
import { formatDateLong, formatPrice, parseDateTime, parseIstDateTimeMs } from '../utils/format'

const FILTERS = [
  { key: 'ACTIVE', label: 'Active' },
  { key: 'COMPLETED', label: 'Completed' },
  { key: 'CANCELLED', label: 'Cancelled' },
  { key: 'ALL', label: 'All' },
]

export default function MyBookings() {
  const location = useLocation()
  const justBookedId = location.state?.justBooked

  const [bookings, setBookings] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [filter, setFilter] = useState('ACTIVE')

  const [successBanner, setSuccessBanner] = useState(
    justBookedId ? 'Booking requested. The owner will confirm it shortly.' : '',
  )
  const [actionError, setActionError] = useState('')
  const [dialog, setDialog] = useState(null)
  const [acting, setActing] = useState(false)
  const [nowMs, setNowMs] = useState(() => Date.now())

  useEffect(() => {
    const timer = setInterval(() => {
      setNowMs(Date.now())
    }, 30000)
    return () => clearInterval(timer)
  }, [])

  const loadBookings = useCallback(() => {
    setNowMs(Date.now())
    setLoading(true)
    setError('')
    apiClient
      .get('/api/bookings/mine')
      .then((res) => {
        setBookings(res.data || [])
      })
      .catch((err) => {
        setError(getErrorMessage(err))
      })
      .finally(() => {
        setLoading(false)
      })
  }, [])

  useEffect(() => {
    loadBookings()
  }, [loadBookings])

  const counts = {
    ALL: bookings.length,
    ACTIVE: bookings.filter(
      (b) => b.status === 'PENDING' || b.status === 'CONFIRMED' || b.status === 'CHECKED_IN',
    ).length,
    COMPLETED: bookings.filter((b) => b.status === 'COMPLETED').length,
    CANCELLED: bookings.filter((b) => b.status === 'CANCELLED').length,
  }

  const filteredBookings = bookings.filter((b) => {
    if (filter === 'ACTIVE') {
      return b.status === 'PENDING' || b.status === 'CONFIRMED' || b.status === 'CHECKED_IN'
    }
    if (filter === 'COMPLETED') return b.status === 'COMPLETED'
    if (filter === 'CANCELLED') return b.status === 'CANCELLED'
    return true
  })

  const handleConfirmAction = async () => {
    if (!dialog) return
    setActing(true)
    setActionError('')
    try {
      const endpoint =
        dialog.type === 'pay'
          ? `/api/bookings/${dialog.booking.id}/pay`
          : `/api/bookings/${dialog.booking.id}/cancel`
      const res = await apiClient.patch(endpoint)
      setBookings((prev) => prev.map((b) => (b.id === res.data.id ? res.data : b)))
      setSuccessBanner(
        dialog.type === 'pay'
          ? 'Demo payment recorded (simulated; no real charge).'
          : 'Booking cancelled.'
      )
      setDialog(null)
    } catch (err) {
      setActionError(getErrorMessage(err))
      setDialog(null)
    } finally {
      setActing(false)
    }
  }

  return (
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6 sm:py-10">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#E4E4E7] pb-5">
        <h1 className="font-display text-4xl text-[#0C0C0E]">My Bookings</h1>
        <button
          type="button"
          onClick={loadBookings}
          disabled={loading}
          className="rounded-full border border-[#D4D4D8] bg-white px-4 py-2 text-xs font-semibold text-[#0C0C0E] transition-colors hover:border-[#0C0C0E] disabled:opacity-60"
        >
          Refresh
        </button>
      </div>

      {successBanner && (
        <div
          className="mt-5 flex items-center justify-between gap-3 rounded-xl border border-green-300 bg-green-50 px-4 py-3 text-sm text-green-800"
          role="status"
        >
          <span>{successBanner}</span>
          <button
            type="button"
            onClick={() => setSuccessBanner('')}
            className="text-xs font-semibold text-green-900 hover:underline"
          >
            Dismiss
          </button>
        </div>
      )}

      {actionError && (
        <div
          className="mt-5 flex items-center justify-between gap-3 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
          role="alert"
        >
          <span>{actionError}</span>
          <button
            type="button"
            onClick={() => setActionError('')}
            className="text-xs font-semibold text-red-800 hover:underline"
          >
            Dismiss
          </button>
        </div>
      )}

      <div className="mt-5 flex flex-wrap gap-2">
        {FILTERS.map((f) => (
          <button
            key={f.key}
            type="button"
            onClick={() => setFilter(f.key)}
            className={`tabular-nums rounded-full px-4 py-1.5 text-xs font-semibold transition-colors ${
              filter === f.key
                ? 'bg-[#0C0C0E] text-white'
                : 'border border-[#D4D4D8] bg-white text-[#52525B] hover:border-[#0C0C0E] hover:text-[#0C0C0E]'
            }`}
          >
            {f.label} ({counts[f.key]})
          </button>
        ))}
      </div>

      <div className="mt-6">
        {loading && <Spinner label="Loading bookings..." />}

        {!loading && error && <ErrorMessage message={error} />}

        {!loading && !error && bookings.length === 0 && (
          <div className="rounded-2xl border border-[#E4E4E7] bg-white p-10 text-center">
            <p className="font-display text-2xl text-[#0C0C0E]">No bookings yet</p>
            <Link
              to="/search"
              className="mt-5 inline-block rounded-full bg-[#E04826] px-6 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-[#C63A1B]"
            >
              Find parking
            </Link>
          </div>
        )}

        {!loading && !error && bookings.length > 0 && filteredBookings.length === 0 && (
          <div className="rounded-2xl border border-[#E4E4E7] bg-white p-10 text-center text-sm text-[#52525B]">
            Nothing here.
          </div>
        )}

        {!loading && !error && filteredBookings.length > 0 && (
          <div className="space-y-4">
            {filteredBookings.map((booking) => {
              const start = parseDateTime(booking.startTime)
              const end = parseDateTime(booking.endTime)
              const isJustBooked = justBookedId === booking.id
              const startMs = parseIstDateTimeMs(booking.startTime)
              const canPay = booking.status === 'CONFIRMED' && booking.paymentStatus === 'UNPAID'
              const canCancel =
                (booking.status === 'PENDING' || booking.status === 'CONFIRMED') &&
                startMs !== null &&
                nowMs < startMs

              return (
                <article
                  key={booking.id}
                  className={`rounded-2xl border bg-white p-5 transition-colors sm:p-6 ${
                    isJustBooked
                      ? 'border-[#E04826] ring-2 ring-[#E04826]'
                      : 'border-[#E4E4E7]'
                  }`}
                >
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div>
                      <Link
                        to={`/listings/${booking.listingId}`}
                        className="font-display text-2xl text-[#0C0C0E] transition-colors hover:text-[#E04826]"
                      >
                        {booking.listingTitle}
                      </Link>
                      <p className="mt-0.5 text-sm text-[#52525B]">{booking.listingAddress}</p>
                    </div>
                    <div className="flex flex-wrap items-center gap-2">
                      <StatusBadge type="booking" value={booking.status} />
                      <StatusBadge type="payment" value={booking.paymentStatus} />
                    </div>
                  </div>

                  <div className="mt-4 flex flex-wrap items-center justify-between gap-4 border-t border-[#E4E4E7] pt-3.5 text-sm">
                    <div className="tabular-nums text-[#52525B]">
                      <span className="font-medium text-[#0C0C0E]">{formatDateLong(start.date)}</span>
                      <span className="mx-2 text-[#D4D4D8]">|</span>
                      <span>
                        {start.time} - {end.time}
                      </span>
                    </div>
                    <p className="tabular-nums text-lg font-bold text-[#0C0C0E]">
                      {formatPrice(booking.totalAmount)}
                    </p>
                  </div>

                  {booking.status === 'CONFIRMED' &&
                    booking.paymentStatus === 'PAID' &&
                    booking.checkinCode && (
                      <div className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-[#E4E4E7] bg-[#FAFAF8] px-4 py-3">
                        <div>
                          <p className="text-xs font-semibold text-[#0C0C0E]">Check-in code</p>
                          <p className="text-[11px] text-[#52525B]">
                            Share this code with the owner on arrival (valid 15 min before start until end).
                          </p>
                        </div>
                        <span className="tabular-nums rounded-lg border border-[#D4D4D8] bg-white px-3.5 py-1.5 text-lg font-bold tracking-[0.22em] text-[#0C0C0E]">
                          {booking.checkinCode}
                        </span>
                      </div>
                    )}

                  {(canPay || canCancel) && (
                    <div className="mt-4 flex flex-wrap items-center justify-end gap-2.5">
                      {canPay && (
                        <button
                          type="button"
                          onClick={() => setDialog({ type: 'pay', booking })}
                          className="rounded-full bg-[#E04826] px-5 py-2 text-xs font-semibold text-white transition-colors hover:bg-[#C63A1B]"
                        >
                          Simulate payment
                        </button>
                      )}
                      {canCancel && (
                        <button
                          type="button"
                          onClick={() => setDialog({ type: 'cancel', booking })}
                          className="rounded-full border border-red-200 bg-white px-5 py-2 text-xs font-semibold text-red-600 transition-colors hover:bg-red-50"
                        >
                          Cancel
                        </button>
                      )}
                    </div>
                  )}
                </article>
              )
            })}
          </div>
        )}
      </div>

      <ConfirmDialog
        open={Boolean(dialog)}
        title={dialog?.type === 'pay' ? 'Demo payment' : 'Cancel this booking?'}
        message={
          dialog?.type === 'pay'
            ? `This is a demo. No real money is charged. Pay ${formatPrice(dialog.booking.totalAmount)}?`
            : dialog?.booking.paymentStatus === 'PAID'
              ? 'Are you sure you want to cancel this booking? The demo payment will be refunded.'
              : 'Are you sure you want to cancel this booking?'
        }
        confirmLabel={dialog?.type === 'pay' ? 'Confirm demo payment' : 'Cancel booking'}
        danger={dialog?.type === 'cancel'}
        loading={acting}
        onConfirm={handleConfirmAction}
        onCancel={() => setDialog(null)}
      />
    </div>
  )
}
