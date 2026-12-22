import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import apiClient from '../api/client'
import ErrorMessage from '../components/ErrorMessage'
import Spinner from '../components/Spinner'
import { useAuth } from '../context/AuthContext'
import { getErrorMessage } from '../utils/errors'
import {
  durationHours,
  formatPrice,
  formatTimeShort,
  todayString,
  tomorrowString,
  vehicleLabel,
} from '../utils/format'
import { buildDirectionsUrl } from '../utils/maps'

const DAYS_OF_WEEK = [
  { key: 'MONDAY', label: 'Monday' },
  { key: 'TUESDAY', label: 'Tuesday' },
  { key: 'WEDNESDAY', label: 'Wednesday' },
  { key: 'THURSDAY', label: 'Thursday' },
  { key: 'FRIDAY', label: 'Friday' },
  { key: 'SATURDAY', label: 'Saturday' },
  { key: 'SUNDAY', label: 'Sunday' },
]

function toMinutes(timeStr) {
  const [h, m] = timeStr.split(':').map(Number)
  return h * 60 + m
}

export default function ListingDetail() {
  const { id } = useParams()
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const location = useLocation()
  const { user } = useAuth()

  const [listing, setListing] = useState(null)
  const [rules, setRules] = useState([])
  const [loading, setLoading] = useState(true)
  const [notFound, setNotFound] = useState(false)
  const [loadError, setLoadError] = useState('')
  const [imgFailed, setImgFailed] = useState(false)

  const [date, setDate] = useState(() => searchParams.get('date') || tomorrowString())
  const [startTime, setStartTime] = useState(() => searchParams.get('startTime') || '10:00')
  const [endTime, setEndTime] = useState(() => searchParams.get('endTime') || '12:00')
  const [bookingError, setBookingError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    let active = true
    setLoading(true)
    setNotFound(false)
    setLoadError('')
    setImgFailed(false)

    Promise.all([
      apiClient.get(`/api/listings/${id}`),
      apiClient.get(`/api/listings/${id}/availability`),
    ])
      .then(([listingRes, rulesRes]) => {
        if (!active) return
        setListing(listingRes.data)
        setRules(rulesRes.data || [])
      })
      .catch((err) => {
        if (!active) return
        if (err?.response?.status === 404) {
          setNotFound(true)
        } else {
          setLoadError(getErrorMessage(err))
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [id])

  if (loading) {
    return <Spinner label="Loading listing details..." />
  }

  if (notFound) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16">
        <div className="rounded-2xl border border-[#E4E4E7] bg-white p-10 text-center">
          <h1 className="font-display text-3xl text-[#0C0C0E]">This listing is not available</h1>
          <Link
            to="/search"
            className="mt-6 inline-block rounded-full bg-[#0C0C0E] px-6 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-[#E04826]"
          >
            Back to search
          </Link>
        </div>
      </div>
    )
  }

  if (loadError || !listing) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-12">
        <ErrorMessage message={loadError || 'Unable to load listing.'} />
      </div>
    )
  }

  const hours = durationHours(startTime, endTime)
  const estimatedTotal = hours > 0 ? Math.round(Number(listing.pricePerHour) * hours * 100) / 100 : 0
  const durationText = hours === 1 ? '1 hr' : `${hours} hrs`

  const rulesByDay = DAYS_OF_WEEK.reduce((acc, day) => {
    acc[day.key] = rules
      .filter((r) => r.dayOfWeek === day.key)
      .sort((a, b) => a.startTime.localeCompare(b.startTime))
    return acc
  }, {})

  const validateBookingWindow = () => {
    const today = todayString()
    if (!date || date < today) {
      return 'Date cannot be in the past.'
    }
    if (!startTime || !endTime) {
      return 'Please select both start and end times.'
    }
    const startMins = toMinutes(startTime)
    const endMins = toMinutes(endTime)
    if (endMins <= startMins) {
      return 'End time must be after start time.'
    }
    if (endMins - startMins < 30) {
      return 'Parking duration must be at least 30 minutes.'
    }
    return ''
  }

  const handleBook = async (e) => {
    e.preventDefault()
    if (!user) {
      navigate('/login', { state: { from: location.pathname + location.search } })
      return
    }
    if (user.role !== 'DRIVER') return

    const validationErr = validateBookingWindow()
    if (validationErr) {
      setBookingError(validationErr)
      return
    }

    setBookingError('')
    setSubmitting(true)
    try {
      const res = await apiClient.post('/api/bookings', {
        listingId: Number(id),
        date,
        startTime,
        endTime,
      })
      navigate('/my-bookings', { state: { justBooked: res.data.id } })
    } catch (err) {
      setBookingError(getErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  const isOwnListing = user?.role === 'OWNER' && user.id === listing.ownerId
  const isOtherOwner = user?.role === 'OWNER' && user.id !== listing.ownerId
  const directionsUrl = buildDirectionsUrl(listing.latitude, listing.longitude)

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 sm:py-10">
      <div className="mb-6">
        <Link to="/search" className="text-xs font-semibold text-[#52525B] hover:text-[#0C0C0E]">
          &larr; Back to search
        </Link>
      </div>

      <div className="grid grid-cols-1 gap-8 lg:grid-cols-12">
        <div className="space-y-6 lg:col-span-7">
          <div className="overflow-hidden rounded-2xl border border-[#E4E4E7] bg-white">
            <div className="aspect-video w-full bg-[#F2F1ED]">
              {listing.photoUrl && !imgFailed ? (
                <img
                  src={listing.photoUrl}
                  alt={listing.title}
                  onError={() => setImgFailed(true)}
                  className="h-full w-full object-cover"
                />
              ) : (
                <div className="flex h-full w-full items-center justify-center bg-[#F2F1ED] font-display text-5xl text-[#71717A]">
                  P
                </div>
              )}
            </div>

            <div className="p-6 sm:p-8">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h1 className="font-display text-4xl leading-tight text-[#0C0C0E]">
                    {listing.title}
                  </h1>
                  <p className="mt-1.5 text-sm text-[#52525B]">
                    {listing.address}, {listing.city}
                  </p>
                </div>
                <div className="flex flex-col items-end gap-1.5">
                  <span className="rounded-full border border-[#E4E4E7] bg-[#FAFAF8] px-3 py-1 text-xs font-semibold text-[#0C0C0E]">
                    {vehicleLabel(listing.vehicleType)}
                  </span>
                  {listing.parkingDetails && (
                    <p className="max-w-xs text-right text-xs text-[#52525B]">
                      {listing.parkingDetails}
                    </p>
                  )}
                </div>
              </div>

              <div className="mt-5 flex flex-wrap items-center justify-between gap-4 border-y border-[#E4E4E7] py-4">
                <p className="tabular-nums text-xl font-bold text-[#0C0C0E]">
                  {formatPrice(listing.pricePerHour)}
                  <span className="text-sm font-normal text-[#71717A]">/hr</span>
                </p>
                {directionsUrl && (
                  <a
                    href={directionsUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="rounded-full border border-[#D4D4D8] bg-white px-4 py-1.5 text-xs font-semibold text-[#0C0C0E] transition-colors hover:border-[#E04826] hover:text-[#E04826]"
                  >
                    Get directions &rarr;
                  </a>
                )}
              </div>

              {listing.description && (
                <p className="mt-5 text-sm leading-relaxed text-[#52525B]">{listing.description}</p>
              )}

              <p className="mt-5 text-xs font-medium text-[#71717A]">
                Listed by <span className="text-[#0C0C0E]">{listing.ownerName}</span>
              </p>
            </div>
          </div>

          <div className="rounded-2xl border border-[#E4E4E7] bg-white p-6 sm:p-8">
            <h2 className="font-display text-2xl text-[#0C0C0E]">Weekly availability</h2>
            <dl className="mt-4 divide-y divide-[#E4E4E7]">
              {DAYS_OF_WEEK.map((day) => {
                const dayRules = rulesByDay[day.key]
                return (
                  <div key={day.key} className="flex items-center justify-between py-3 text-sm">
                    <dt className="font-medium text-[#0C0C0E]">{day.label}</dt>
                    <dd
                      className={`tabular-nums ${
                        dayRules.length > 0 ? 'font-medium text-[#52525B]' : 'text-[#A1A1AA]'
                      }`}
                    >
                      {dayRules.length > 0
                        ? dayRules
                            .map((r) => `${formatTimeShort(r.startTime)} - ${formatTimeShort(r.endTime)}`)
                            .join(', ')
                        : 'Not available'}
                    </dd>
                  </div>
                )
              })}
            </dl>
          </div>
        </div>

        <div className="lg:col-span-5">
          <div className="rounded-2xl border border-[#E4E4E7] bg-white p-6 sm:p-7 lg:sticky lg:top-20">
            <h2 className="font-display text-3xl text-[#0C0C0E]">Book this spot</h2>

            <form onSubmit={handleBook} className="mt-5 space-y-4">
              <div>
                <label htmlFor="book-date" className="block text-xs font-semibold text-[#0C0C0E]">
                  Date
                </label>
                <input
                  id="book-date"
                  type="date"
                  min={todayString()}
                  value={date}
                  onChange={(e) => setDate(e.target.value)}
                  className="tabular-nums mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3.5 py-2.5 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label htmlFor="book-start" className="block text-xs font-semibold text-[#0C0C0E]">
                    Start time
                  </label>
                  <input
                    id="book-start"
                    type="time"
                    step={1800}
                    value={startTime}
                    onChange={(e) => setStartTime(e.target.value)}
                    className="tabular-nums mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3.5 py-2.5 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
                  />
                </div>
                <div>
                  <label htmlFor="book-end" className="block text-xs font-semibold text-[#0C0C0E]">
                    End time
                  </label>
                  <input
                    id="book-end"
                    type="time"
                    step={1800}
                    value={endTime}
                    onChange={(e) => setEndTime(e.target.value)}
                    className="tabular-nums mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3.5 py-2.5 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
                  />
                </div>
              </div>

              {hours > 0 && (
                <div className="rounded-xl border border-[#E4E4E7] bg-[#FAFAF8] px-4 py-3.5 text-sm text-[#0C0C0E]">
                  Estimated total:{' '}
                  <span className="tabular-nums font-bold text-[#E04826]">
                    {formatPrice(estimatedTotal)}
                  </span>{' '}
                  for <span className="tabular-nums font-medium">{durationText}</span>
                </div>
              )}

              <ErrorMessage message={bookingError} />

              {!user && (
                <button
                  type="button"
                  onClick={() => navigate('/login', { state: { from: location.pathname + location.search } })}
                  className="w-full rounded-full bg-[#0C0C0E] px-5 py-3 text-sm font-semibold text-white transition-colors hover:bg-[#E04826]"
                >
                  Log in to book
                </button>
              )}

              {isOwnListing && (
                <button
                  type="button"
                  disabled
                  className="w-full cursor-not-allowed rounded-full bg-[#F4F4F5] px-5 py-3 text-sm font-semibold text-[#71717A]"
                >
                  This is your listing
                </button>
              )}

              {isOtherOwner && (
                <button
                  type="button"
                  disabled
                  className="w-full cursor-not-allowed rounded-full bg-[#F4F4F5] px-5 py-3 text-sm font-semibold text-[#71717A]"
                >
                  Log in with a driver account to book
                </button>
              )}

              {user?.role === 'DRIVER' && (
                <button
                  type="submit"
                  disabled={submitting}
                  className="w-full rounded-full bg-[#E04826] px-5 py-3 text-sm font-semibold text-white transition-colors hover:bg-[#C63A1B] disabled:opacity-60"
                >
                  {submitting ? 'Requesting...' : 'Request booking'}
                </button>
              )}
            </form>
          </div>
        </div>
      </div>
    </div>
  )
}
