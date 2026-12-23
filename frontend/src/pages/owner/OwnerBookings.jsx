import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import apiClient from '../../api/client'
import ConfirmDialog from '../../components/ConfirmDialog'
import ErrorMessage from '../../components/ErrorMessage'
import Spinner from '../../components/Spinner'
import StatusBadge from '../../components/StatusBadge'
import { getErrorMessage } from '../../utils/errors'
import { formatDateLong, formatPrice, parseDateTime, parseIstDateTimeMs } from '../../utils/format'

const FILTERS = [
  { key: 'ACTIVE', label: 'Active' },
  { key: 'PENDING', label: 'Pending' },
  { key: 'CONFIRMED', label: 'Confirmed' },
  { key: 'COMPLETED', label: 'Completed' },
  { key: 'CANCELLED', label: 'Cancelled' },
  { key: 'ALL', label: 'All' },
]

const DIALOG_COPY = {
  confirm: {
    title: 'Confirm this booking?',
    confirmLabel: 'Confirm booking',
    danger: false,
    success: 'Booking confirmed.',
  },
  complete: {
    title: 'Mark booking as completed?',
    confirmLabel: 'Mark completed',
    danger: false,
    success: 'Booking marked as completed.',
  },
  cancel: {
    title: 'Cancel this booking?',
    confirmLabel: 'Cancel booking',
    danger: true,
    success: 'Booking cancelled.',
  },
}

export default function OwnerBookings() {
  const [bookings, setBookings] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [filter, setFilter] = useState('ACTIVE')

  const [successBanner, setSuccessBanner] = useState('')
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
      .get('/api/owner/bookings')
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
    ACTIVE: bookings.filter((b) => b.status === 'PENDING' || b.status === 'CONFIRMED').length,
    PENDING: bookings.filter((b) => b.status === 'PENDING').length,
    CONFIRMED: bookings.filter((b) => b.status === 'CONFIRMED').length,
    COMPLETED: bookings.filter((b) => b.status === 'COMPLETED').length,
    CANCELLED: bookings.filter((b) => b.status === 'CANCELLED').length,
  }

  const filteredBookings = bookings.filter((b) => {
    if (filter === 'ACTIVE') return b.status === 'PENDING' || b.status === 'CONFIRMED'
    if (filter === 'ALL') return true
    return b.status === filter
  })

  const handleConfirmAction = async () => {
    if (!dialog) return
    setActing(true)
    setActionError('')
    setSuccessBanner('')
    try {
      const res = await apiClient.patch(`/api/bookings/${dialog.booking.id}/${dialog.type}`)
      setBookings((prev) => prev.map((b) => (b.id === res.data.id ? res.data : b)))
      setSuccessBanner(DIALOG_COPY[dialog.type].success)
      setDialog(null)
    } catch (err) {
      setActionError(getErrorMessage(err))
      setDialog(null)
    } finally {
      setActing(false)
    }
  }

  const dialogConfig = dialog ? DIALOG_COPY[dialog.type] : null
  const dialogMessage = (() => {
    if (!dialog) return ''
    const start = parseDateTime(dialog.booking.startTime)
    const end = parseDateTime(dialog.booking.endTime)
    const summary = `${dialog.booking.driverName} · ${formatDateLong(start.date)} (${start.time} - ${end.time})`
    if (dialog.type === 'confirm') {
      return `Confirm ${summary} for ${dialog.booking.listingTitle}?`
    }
    if (dialog.type === 'complete') {
      return `Mark ${summary} as completed? This can only be done at or after the booking start time.`
    }
    return dialog.booking.paymentStatus === 'PAID'
      ? `Cancel ${summary}? The demo payment will be refunded.`
      : `Cancel ${summary}?`
  })()

  return (
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6 sm:py-10">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#E4E4E7] pb-5">
        <div>
          <h1 className="font-display text-4xl text-[#0C0C0E]">Owner Bookings</h1>
          <p className="mt-1 text-sm text-[#52525B]">
            Review incoming reservations, confirm slots, and mark completed stays.
          </p>
        </div>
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
            <p className="mt-2 text-sm text-[#52525B]">
              Make sure your listings have weekly availability rules so drivers can book them.
            </p>
            <Link
              to="/owner/listings"
              className="mt-5 inline-block rounded-full bg-[#E04826] px-6 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-[#C63A1B]"
            >
              Manage listings
            </Link>
          </div>
        )}

        {!loading && !error && bookings.length > 0 && filteredBookings.length === 0 && (
          <div className="rounded-2xl border border-[#E4E4E7] bg-white p-10 text-center text-sm text-[#52525B]">
            No {filter.toLowerCase()} bookings.
          </div>
        )}

        {!loading && !error && filteredBookings.length > 0 && (
          <div className="space-y-4">
            {filteredBookings.map((booking) => {
              const start = parseDateTime(booking.startTime)
              const end = parseDateTime(booking.endTime)
              const canTransition = booking.status === 'PENDING' || booking.status === 'CONFIRMED'
              const isPaid = booking.paymentStatus === 'PAID'
              const startMs = parseIstDateTimeMs(booking.startTime)
              const hasStarted = startMs !== null && nowMs >= startMs
              const canComplete = isPaid && hasStarted
              const completeBlockedReason = !isPaid
                ? 'Awaiting driver payment'
                : !hasStarted
                  ? `Can be completed from ${formatDateLong(start.date)}, ${start.time} IST`
                  : ''

              return (
                <article
                  key={booking.id}
                  className="rounded-2xl border border-[#E4E4E7] bg-white p-5 transition-colors sm:p-6"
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
                      <p className="mt-1.5 text-xs font-medium text-[#0C0C0E]">
                        Driver: <span className="text-[#52525B]">{booking.driverName}</span>
                      </p>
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

                  {canTransition && (
                    <div className="mt-4 flex flex-wrap items-center justify-end gap-2.5">
                      {booking.status === 'CONFIRMED' && completeBlockedReason && (
                        <p className="mr-auto text-xs font-medium text-[#52525B]">
                          {completeBlockedReason}
                        </p>
                      )}
                      {booking.status === 'PENDING' && (
                        <button
                          type="button"
                          onClick={() => setDialog({ type: 'confirm', booking })}
                          className="rounded-full bg-[#0C0C0E] px-5 py-2 text-xs font-semibold text-white transition-colors hover:bg-[#E04826]"
                        >
                          Confirm
                        </button>
                      )}
                      {booking.status === 'CONFIRMED' && (
                        <button
                          type="button"
                          disabled={!canComplete}
                          onClick={() => setDialog({ type: 'complete', booking })}
                          className={
                            canComplete
                              ? 'rounded-full bg-[#E04826] px-5 py-2 text-xs font-semibold text-white transition-colors hover:bg-[#C63A1B]'
                              : 'cursor-not-allowed rounded-full bg-[#E4E4E7] px-5 py-2 text-xs font-semibold text-[#71717A]'
                          }
                        >
                          Complete
                        </button>
                      )}
                      <button
                        type="button"
                        onClick={() => setDialog({ type: 'cancel', booking })}
                        className="rounded-full border border-red-200 bg-white px-5 py-2 text-xs font-semibold text-red-600 transition-colors hover:bg-red-50"
                      >
                        Cancel
                      </button>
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
        title={dialogConfig?.title || ''}
        message={dialogMessage}
        confirmLabel={dialogConfig?.confirmLabel || 'Confirm'}
        danger={Boolean(dialogConfig?.danger)}
        loading={acting}
        onConfirm={handleConfirmAction}
        onCancel={() => setDialog(null)}
      />
    </div>
  )
}
