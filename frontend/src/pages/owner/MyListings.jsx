import { useCallback, useEffect, useState } from 'react'
import apiClient from '../../api/client'
import ConfirmDialog from '../../components/ConfirmDialog'
import ErrorMessage from '../../components/ErrorMessage'
import Spinner from '../../components/Spinner'
import { getErrorMessage } from '../../utils/errors'
import { formatPrice, formatTimeShort, vehicleLabel } from '../../utils/format'

const VEHICLE_TYPES = ['BIKE', 'CAR', 'SUV']

const DAYS_OF_WEEK = [
  { value: 'MONDAY', label: 'Monday' },
  { value: 'TUESDAY', label: 'Tuesday' },
  { value: 'WEDNESDAY', label: 'Wednesday' },
  { value: 'THURSDAY', label: 'Thursday' },
  { value: 'FRIDAY', label: 'Friday' },
  { value: 'SATURDAY', label: 'Saturday' },
  { value: 'SUNDAY', label: 'Sunday' },
]

const DAY_INDEX = Object.fromEntries(DAYS_OF_WEEK.map((d, idx) => [d.value, idx]))
const DAY_LABEL = Object.fromEntries(DAYS_OF_WEEK.map((d) => [d.value, d.label]))

const EMPTY_FORM = {
  title: '',
  description: '',
  address: '',
  city: '',
  latitude: '',
  longitude: '',
  vehicleType: 'CAR',
  pricePerHour: '',
  photoUrl: '',
  parkingDetails: '',
}

function sortRules(rules) {
  return [...rules].sort((a, b) => {
    const dayDiff = (DAY_INDEX[a.dayOfWeek] ?? 99) - (DAY_INDEX[b.dayOfWeek] ?? 99)
    if (dayDiff !== 0) return dayDiff
    return String(a.startTime).localeCompare(String(b.startTime))
  })
}

function validateListingForm(form) {
  const title = form.title.trim()
  const description = form.description.trim()
  const address = form.address.trim()
  const city = form.city.trim()
  const photoUrl = form.photoUrl.trim()
  const parkingDetails = form.parkingDetails.trim()
  const lat = Number(form.latitude)
  const lng = Number(form.longitude)
  const price = Number(form.pricePerHour)

  if (!title) return 'Title is required.'
  if (title.length > 150) return 'Title must be at most 150 characters.'
  if (description.length > 500) return 'Description must be at most 500 characters.'
  if (!address) return 'Address is required.'
  if (address.length > 255) return 'Address must be at most 255 characters.'
  if (!city) return 'City is required.'
  if (city.length > 80) return 'City must be at most 80 characters.'
  if (form.latitude === '' || Number.isNaN(lat) || lat < -90 || lat > 90) {
    return 'Latitude must be a number between -90 and 90.'
  }
  if (form.longitude === '' || Number.isNaN(lng) || lng < -180 || lng > 180) {
    return 'Longitude must be a number between -180 and 180.'
  }
  if (!VEHICLE_TYPES.includes(form.vehicleType)) {
    return 'Please select a valid vehicle type.'
  }
  if (form.pricePerHour === '' || Number.isNaN(price) || price < 1 || price > 99999) {
    return 'Price per hour must be between ₹1 and ₹99,999.'
  }
  if (photoUrl.length > 500) return 'Photo URL must be at most 500 characters.'
  if (parkingDetails.length > 200) return 'Parking details must be at most 200 characters.'
  return ''
}

export default function MyListings() {
  const [listings, setListings] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [filter, setFilter] = useState('ALL')

  const [successBanner, setSuccessBanner] = useState('')
  const [actionError, setActionError] = useState('')

  // Create / Edit modal state
  const [modalOpen, setModalOpen] = useState(false)
  const [editingListing, setEditingListing] = useState(null)
  const [form, setForm] = useState(EMPTY_FORM)
  const [formError, setFormError] = useState('')
  const [saving, setSaving] = useState(false)
  const [locating, setLocating] = useState(false)
  const [locationNote, setLocationNote] = useState('')
  const [locationError, setLocationError] = useState('')

  // Deactivate confirm dialog state
  const [deactivateTarget, setDeactivateTarget] = useState(null)
  const [deactivating, setDeactivating] = useState(false)

  // Availability management state (keyed by listingId)
  const [expandedListingId, setExpandedListingId] = useState(null)
  const [rulesByListing, setRulesByListing] = useState({})
  const [rulesLoadingId, setRulesLoadingId] = useState(null)
  const [rulesErrorByListing, setRulesErrorByListing] = useState({})
  const [ruleForms, setRuleForms] = useState({})
  const [ruleSubmittingId, setRuleSubmittingId] = useState(null)
  const [deletingRuleId, setDeletingRuleId] = useState(null)

  const loadListings = useCallback(() => {
    setLoading(true)
    setError('')
    apiClient
      .get('/api/listings/mine')
      .then((res) => {
        setListings(res.data || [])
      })
      .catch((err) => {
        setError(getErrorMessage(err))
      })
      .finally(() => {
        setLoading(false)
      })
  }, [])

  useEffect(() => {
    loadListings()
  }, [loadListings])

  useEffect(() => {
    if (!modalOpen) return
    const onKeyDown = (e) => {
      if (e.key === 'Escape' && !saving) {
        setModalOpen(false)
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [modalOpen, saving])

  const openCreateModal = () => {
    setEditingListing(null)
    setForm(EMPTY_FORM)
    setFormError('')
    setLocating(false)
    setLocationNote('')
    setLocationError('')
    setModalOpen(true)
  }

  const openEditModal = (listing) => {
    setEditingListing(listing)
    setForm({
      title: listing.title || '',
      description: listing.description || '',
      address: listing.address || '',
      city: listing.city || '',
      latitude: listing.latitude ?? '',
      longitude: listing.longitude ?? '',
      vehicleType: listing.vehicleType || 'CAR',
      pricePerHour: listing.pricePerHour ?? '',
      photoUrl: listing.photoUrl || '',
      parkingDetails: listing.parkingDetails || '',
    })
    setFormError('')
    setLocating(false)
    setLocationNote('')
    setLocationError('')
    setModalOpen(true)
  }

  const handleFormChange = (field, value) => {
    if (field === 'latitude' || field === 'longitude') {
      setLocationError('')
    }
    setForm((prev) => ({ ...prev, [field]: value }))
  }

  const handleUseCurrentLocation = () => {
    setLocationNote('')
    setLocationError('')

    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      setLocationError('Geolocation is not supported by your browser. Please enter coordinates manually.')
      return
    }

    setLocating(true)
    navigator.geolocation.getCurrentPosition(
      (position) => {
        const lat = Number(position.coords.latitude.toFixed(6))
        const lng = Number(position.coords.longitude.toFixed(6))
        const nextForm = {
          ...form,
          latitude: String(lat),
          longitude: String(lng),
        }
        setForm(nextForm)
        setLocating(false)

        if (Number.isNaN(lat) || lat < -90 || lat > 90 || Number.isNaN(lng) || lng < -180 || lng > 180) {
          setLocationError('Detected coordinates are out of valid range. Please enter them manually.')
          return
        }
        setLocationNote('Location detected. Verify it matches the parking spot.')
      },
      (err) => {
        setLocating(false)
        if (err?.code === 1) {
          setLocationError('Location permission denied. Allow access in your browser or enter coordinates manually.')
        } else if (err?.code === 2) {
          setLocationError('Location information is unavailable right now. Please enter coordinates manually.')
        } else if (err?.code === 3) {
          setLocationError('Location request timed out. Please try again or enter coordinates manually.')
        } else {
          setLocationError('Unable to detect your location. Please enter coordinates manually.')
        }
      },
      {
        enableHighAccuracy: true,
        timeout: 10000,
      },
    )
  }

  const handleSaveListing = async (e) => {
    e.preventDefault()
    const validationError = validateListingForm(form)
    if (validationError) {
      setFormError(validationError)
      return
    }

    const payload = {
      title: form.title.trim(),
      description: form.description.trim() || null,
      address: form.address.trim(),
      city: form.city.trim(),
      latitude: Number(form.latitude),
      longitude: Number(form.longitude),
      vehicleType: form.vehicleType,
      pricePerHour: Number(form.pricePerHour),
      photoUrl: form.photoUrl.trim() || null,
      parkingDetails: form.parkingDetails.trim() || null,
    }

    setSaving(true)
    setFormError('')
    setActionError('')
    try {
      if (editingListing) {
        const res = await apiClient.put(`/api/listings/${editingListing.id}`, payload)
        setListings((prev) => prev.map((item) => (item.id === res.data.id ? res.data : item)))
        setSuccessBanner(`Updated "${res.data.title}".`)
      } else {
        const res = await apiClient.post('/api/listings', payload)
        setListings((prev) => [res.data, ...prev])
        setSuccessBanner(`Created "${res.data.title}". Add weekly availability rules so drivers can book it.`)
      }
      setModalOpen(false)
    } catch (err) {
      setFormError(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const handleConfirmDeactivate = async () => {
    if (!deactivateTarget) return
    setDeactivating(true)
    setActionError('')
    try {
      await apiClient.delete(`/api/listings/${deactivateTarget.id}`)
      setListings((prev) =>
        prev.map((item) => (item.id === deactivateTarget.id ? { ...item, active: false } : item)),
      )
      if (expandedListingId === deactivateTarget.id) {
        setExpandedListingId(null)
      }
      setSuccessBanner(`Deactivated "${deactivateTarget.title}".`)
      setDeactivateTarget(null)
    } catch (err) {
      setActionError(getErrorMessage(err))
      setDeactivateTarget(null)
    } finally {
      setDeactivating(false)
    }
  }

  const fetchRulesForListing = async (listingId) => {
    setRulesLoadingId(listingId)
    setRulesErrorByListing((prev) => ({ ...prev, [listingId]: '' }))
    try {
      const res = await apiClient.get(`/api/listings/${listingId}/availability`)
      setRulesByListing((prev) => ({ ...prev, [listingId]: sortRules(res.data || []) }))
    } catch (err) {
      setRulesErrorByListing((prev) => ({ ...prev, [listingId]: getErrorMessage(err) }))
    } finally {
      setRulesLoadingId(null)
    }
  }

  const handleToggleAvailability = (listing) => {
    if (!listing.active) return
    if (expandedListingId === listing.id) {
      setExpandedListingId(null)
      return
    }
    setExpandedListingId(listing.id)
    setRuleForms((prev) => ({
      ...prev,
      [listing.id]: prev[listing.id] || {
        dayOfWeek: 'MONDAY',
        startTime: '09:00',
        endTime: '18:00',
      },
    }))
    if (!rulesByListing[listing.id]) {
      fetchRulesForListing(listing.id)
    }
  }

  const updateRuleForm = (listingId, field, value) => {
    setRuleForms((prev) => ({
      ...prev,
      [listingId]: {
        ...(prev[listingId] || { dayOfWeek: 'MONDAY', startTime: '09:00', endTime: '18:00' }),
        [field]: value,
      },
    }))
  }

  const handleAddRule = async (e, listingId) => {
    e.preventDefault()
    const current = ruleForms[listingId] || {
      dayOfWeek: 'MONDAY',
      startTime: '09:00',
      endTime: '18:00',
    }
    if (!current.startTime || !current.endTime) {
      setRulesErrorByListing((prev) => ({ ...prev, [listingId]: 'Start and end time are required.' }))
      return
    }
    if (current.endTime <= current.startTime) {
      setRulesErrorByListing((prev) => ({ ...prev, [listingId]: 'End time must be after start time.' }))
      return
    }

    setRuleSubmittingId(listingId)
    setRulesErrorByListing((prev) => ({ ...prev, [listingId]: '' }))
    try {
      const res = await apiClient.post(`/api/listings/${listingId}/availability`, {
        dayOfWeek: current.dayOfWeek,
        startTime: current.startTime,
        endTime: current.endTime,
      })
      setRulesByListing((prev) => ({
        ...prev,
        [listingId]: sortRules([...(prev[listingId] || []), res.data]),
      }))
      setSuccessBanner(
        `Added ${DAY_LABEL[res.data.dayOfWeek] || res.data.dayOfWeek} ${formatTimeShort(res.data.startTime)}–${formatTimeShort(res.data.endTime)}.`,
      )
    } catch (err) {
      setRulesErrorByListing((prev) => ({ ...prev, [listingId]: getErrorMessage(err) }))
    } finally {
      setRuleSubmittingId(null)
    }
  }

  const handleDeleteRule = async (listingId, ruleId) => {
    setDeletingRuleId(ruleId)
    setRulesErrorByListing((prev) => ({ ...prev, [listingId]: '' }))
    try {
      await apiClient.delete(`/api/listings/${listingId}/availability/${ruleId}`)
      setRulesByListing((prev) => ({
        ...prev,
        [listingId]: (prev[listingId] || []).filter((r) => r.id !== ruleId),
      }))
    } catch (err) {
      setRulesErrorByListing((prev) => ({ ...prev, [listingId]: getErrorMessage(err) }))
    } finally {
      setDeletingRuleId(null)
    }
  }

  const counts = {
    ALL: listings.length,
    ACTIVE: listings.filter((l) => Boolean(l.active)).length,
    INACTIVE: listings.filter((l) => !l.active).length,
  }

  const filteredListings = listings.filter((l) => {
    if (filter === 'ACTIVE') return Boolean(l.active)
    if (filter === 'INACTIVE') return !l.active
    return true
  })

  return (
    <div className="mx-auto max-w-5xl px-4 py-8 sm:px-6 sm:py-10">
      <div className="flex flex-wrap items-center justify-between gap-4 border-b border-[#E4E4E7] pb-5">
        <div>
          <h1 className="font-display text-4xl text-[#0C0C0E]">My Listings</h1>
          <p className="mt-1 text-sm text-[#52525B]">
            Manage your parking spaces, pricing, and weekly availability windows.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2.5">
          <button
            type="button"
            onClick={loadListings}
            disabled={loading}
            className="rounded-full border border-[#D4D4D8] bg-white px-4 py-2 text-xs font-semibold text-[#0C0C0E] transition-colors hover:border-[#0C0C0E] disabled:opacity-60"
          >
            Refresh
          </button>
          <button
            type="button"
            onClick={openCreateModal}
            className="rounded-full bg-[#E04826] px-5 py-2 text-xs font-semibold text-white transition-colors hover:bg-[#C63A1B]"
          >
            + Add Listing
          </button>
        </div>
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

      {!loading && !error && listings.length > 0 && (
        <div className="mt-5 flex flex-wrap gap-2">
          {[
            { key: 'ALL', label: 'All' },
            { key: 'ACTIVE', label: 'Active' },
            { key: 'INACTIVE', label: 'Inactive' },
          ].map((tab) => {
            const activeTab = filter === tab.key
            return (
              <button
                key={tab.key}
                type="button"
                onClick={() => setFilter(tab.key)}
                className={`rounded-full px-4 py-1.5 text-xs font-semibold transition-colors ${activeTab
                  ? 'bg-[#0C0C0E] text-white'
                  : 'border border-[#D4D4D8] bg-white text-[#52525B] hover:border-[#0C0C0E] hover:text-[#0C0C0E]'
                  }`}
              >
                {tab.label} ({counts[tab.key]})
              </button>
            )
          })}
        </div>
      )}

      {loading && <Spinner label="Loading your listings..." />}

      {!loading && error && (
        <div className="mt-6 space-y-3">
          <ErrorMessage message={error} />
          <button
            type="button"
            onClick={loadListings}
            className="rounded-full border border-[#D4D4D8] bg-white px-4 py-2 text-xs font-semibold text-[#0C0C0E] hover:border-[#0C0C0E]"
          >
            Try again
          </button>
        </div>
      )}

      {!loading && !error && listings.length === 0 && (
        <div className="mt-8 rounded-2xl border border-[#E4E4E7] bg-white p-10 text-center">
          <h2 className="font-display text-2xl text-[#0C0C0E]">No parking listings yet</h2>
          <p className="mx-auto mt-2 max-w-md text-sm text-[#52525B]">
            Add your first residential or commercial parking bay and set weekly availability so nearby drivers can book it.
          </p>
          <button
            type="button"
            onClick={openCreateModal}
            className="mt-6 rounded-full bg-[#E04826] px-6 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-[#C63A1B]"
          >
            Create your first listing
          </button>
        </div>
      )}

      {!loading && !error && listings.length > 0 && filteredListings.length === 0 && (
        <div className="mt-6 rounded-2xl border border-[#E4E4E7] bg-white p-8 text-center">
          <p className="text-sm text-[#52525B]">No listings match this filter.</p>
        </div>
      )}

      {!loading && !error && filteredListings.length > 0 && (
        <div className="mt-6 space-y-4">
          {filteredListings.map((listing) => {
            const isActive = Boolean(listing.active)
            const isExpanded = expandedListingId === listing.id
            const rules = rulesByListing[listing.id] || []
            const rulesLoading = rulesLoadingId === listing.id
            const rulesError = rulesErrorByListing[listing.id] || ''
            const currentRuleForm = ruleForms[listing.id] || {
              dayOfWeek: 'MONDAY',
              startTime: '09:00',
              endTime: '18:00',
            }

            return (
              <article
                key={listing.id}
                className="rounded-2xl border border-[#E4E4E7] bg-white p-5 transition-colors sm:p-6"
              >
                <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <span
                        className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-[11px] font-semibold tracking-wide ${isActive
                          ? 'border border-green-300/80 bg-green-50 text-green-800'
                          : 'border border-zinc-300 bg-zinc-100 text-zinc-700'
                          }`}
                      >
                        {isActive ? 'ACTIVE' : 'INACTIVE'}
                      </span>
                      <span className="inline-flex items-center rounded-full border border-[#E4E4E7] bg-[#FAFAF8] px-2.5 py-0.5 text-[11px] font-semibold text-[#0C0C0E]">
                        {vehicleLabel(listing.vehicleType)}
                      </span>
                      <span className="text-xs font-semibold text-[#E04826]">
                        {formatPrice(listing.pricePerHour)} / hr
                      </span>
                    </div>

                    <h2 className="mt-2 font-display text-2xl text-[#0C0C0E]">{listing.title}</h2>
                    <p className="mt-1 text-sm text-[#52525B]">
                      {listing.address}, {listing.city}
                    </p>
                    {listing.description && (
                      <p className="mt-2 text-sm leading-relaxed text-[#52525B]">
                        {listing.description}
                      </p>
                    )}
                    {listing.parkingDetails && (
                      <p className="mt-1.5 text-xs text-[#52525B]">
                        <span className="font-semibold text-[#0C0C0E]">Parking details:</span>{' '}
                        {listing.parkingDetails}
                      </p>
                    )}
                    <p className="mt-2 text-xs text-[#71717A]">
                      Coordinates: {Number(listing.latitude).toFixed(4)}, {Number(listing.longitude).toFixed(4)}
                    </p>
                  </div>

                  <div className="flex flex-wrap items-center gap-2 sm:justify-end">
                    {isActive && (
                      <button
                        type="button"
                        onClick={() => handleToggleAvailability(listing)}
                        className={`rounded-full px-4 py-2 text-xs font-semibold transition-colors ${isExpanded
                          ? 'bg-[#0C0C0E] text-white'
                          : 'border border-[#D4D4D8] bg-white text-[#0C0C0E] hover:border-[#0C0C0E]'
                          }`}
                      >
                        {isExpanded ? 'Hide Availability' : 'Availability'}
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => openEditModal(listing)}
                      className="rounded-full border border-[#D4D4D8] bg-white px-4 py-2 text-xs font-semibold text-[#0C0C0E] transition-colors hover:border-[#0C0C0E]"
                    >
                      Edit
                    </button>
                    {isActive && (
                      <button
                        type="button"
                        onClick={() => setDeactivateTarget(listing)}
                        className="rounded-full border border-red-200 bg-red-50 px-4 py-2 text-xs font-semibold text-red-700 transition-colors hover:border-red-300 hover:bg-red-100"
                      >
                        Deactivate
                      </button>
                    )}
                  </div>
                </div>

                {!isActive && (
                  <p className="mt-4 rounded-xl border border-[#E4E4E7] bg-[#FAFAF8] px-3.5 py-2.5 text-xs text-[#52525B]">
                    This listing is inactive and hidden from driver search. Availability rules cannot be viewed or modified for inactive listings.
                  </p>
                )}

                {isActive && isExpanded && (
                  <div className="mt-5 border-t border-[#E4E4E7] pt-5">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <h3 className="text-sm font-semibold text-[#0C0C0E]">
                        Weekly Availability Rules
                      </h3>
                      <button
                        type="button"
                        onClick={() => fetchRulesForListing(listing.id)}
                        disabled={rulesLoading}
                        className="text-xs font-semibold text-[#52525B] hover:text-[#0C0C0E] disabled:opacity-60"
                      >
                        Reload rules
                      </button>
                    </div>

                    {rulesError && (
                      <div className="mt-3">
                        <ErrorMessage message={rulesError} />
                      </div>
                    )}

                    {rulesLoading ? (
                      <Spinner label="Loading availability rules..." />
                    ) : rules.length === 0 ? (
                      <p className="mt-3 rounded-xl border border-dashed border-[#D4D4D8] bg-[#FAFAF8] px-4 py-3 text-xs text-[#52525B]">
                        No availability rules yet. Add at least one weekly window below so drivers can find this spot.
                      </p>
                    ) : (
                      <ul className="mt-3 divide-y divide-[#F4F4F5] rounded-xl border border-[#E4E4E7] bg-[#FAFAF8]">
                        {rules.map((rule) => (
                          <li
                            key={rule.id}
                            className="flex items-center justify-between gap-3 px-4 py-2.5 text-sm"
                          >
                            <div className="flex flex-wrap items-center gap-2">
                              <span className="font-semibold text-[#0C0C0E]">
                                {DAY_LABEL[rule.dayOfWeek] || rule.dayOfWeek}
                              </span>
                              <span className="text-[#52525B]">
                                {formatTimeShort(rule.startTime)} – {formatTimeShort(rule.endTime)}
                              </span>
                            </div>
                            <button
                              type="button"
                              disabled={deletingRuleId === rule.id}
                              onClick={() => handleDeleteRule(listing.id, rule.id)}
                              className="rounded-full border border-[#D4D4D8] bg-white px-3 py-1 text-xs font-semibold text-red-700 transition-colors hover:border-red-300 hover:bg-red-50 disabled:opacity-60"
                            >
                              {deletingRuleId === rule.id ? 'Removing...' : 'Remove'}
                            </button>
                          </li>
                        ))}
                      </ul>
                    )}

                    <form
                      onSubmit={(e) => handleAddRule(e, listing.id)}
                      className="mt-4 grid grid-cols-1 gap-3 rounded-xl border border-[#E4E4E7] bg-[#FAFAF8] p-4 sm:grid-cols-4 sm:items-end"
                    >
                      <div>
                        <label
                          htmlFor={`day-${listing.id}`}
                          className="block text-xs font-semibold text-[#0C0C0E]"
                        >
                          Day of week
                        </label>
                        <select
                          id={`day-${listing.id}`}
                          value={currentRuleForm.dayOfWeek}
                          onChange={(e) => updateRuleForm(listing.id, 'dayOfWeek', e.target.value)}
                          className="mt-1 w-full rounded-xl border border-[#D4D4D8] bg-white px-3 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
                        >
                          {DAYS_OF_WEEK.map((d) => (
                            <option key={d.value} value={d.value}>
                              {d.label}
                            </option>
                          ))}
                        </select>
                      </div>

                      <div>
                        <label
                          htmlFor={`start-${listing.id}`}
                          className="block text-xs font-semibold text-[#0C0C0E]"
                        >
                          Start time
                        </label>
                        <input
                          id={`start-${listing.id}`}
                          type="time"
                          value={currentRuleForm.startTime}
                          onChange={(e) => updateRuleForm(listing.id, 'startTime', e.target.value)}
                          required
                          className="mt-1 w-full rounded-xl border border-[#D4D4D8] bg-white px-3 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
                        />
                      </div>

                      <div>
                        <label
                          htmlFor={`end-${listing.id}`}
                          className="block text-xs font-semibold text-[#0C0C0E]"
                        >
                          End time
                        </label>
                        <input
                          id={`end-${listing.id}`}
                          type="time"
                          value={currentRuleForm.endTime}
                          onChange={(e) => updateRuleForm(listing.id, 'endTime', e.target.value)}
                          required
                          className="mt-1 w-full rounded-xl border border-[#D4D4D8] bg-white px-3 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
                        />
                      </div>

                      <button
                        type="submit"
                        disabled={ruleSubmittingId === listing.id}
                        className="rounded-full bg-[#E04826] px-4 py-2.5 text-xs font-semibold text-white transition-colors hover:bg-[#C63A1B] disabled:opacity-60"
                      >
                        {ruleSubmittingId === listing.id ? 'Adding...' : 'Add Rule'}
                      </button>
                    </form>
                  </div>
                )}
              </article>
            )
          })}
        </div>
      )}

      {modalOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto bg-[#0C0C0E]/60 px-4 py-8 backdrop-blur-[2px]"
          role="dialog"
          aria-modal="true"
          aria-labelledby="listing-modal-title"
        >
          <div className="up-reveal w-full max-w-xl rounded-2xl border border-[#E4E4E7] bg-white p-6 shadow-xl sm:p-7">
            <div className="flex items-start justify-between gap-4 border-b border-[#F4F4F5] pb-4">
              <div>
                <h2 id="listing-modal-title" className="font-display text-2xl text-[#0C0C0E]">
                  {editingListing ? 'Edit Listing' : 'Add New Listing'}
                </h2>
                <p className="mt-1 text-xs text-[#52525B]">
                  Provide accurate location coordinates and hourly pricing in INR.
                </p>
              </div>
              <button
                type="button"
                disabled={saving}
                onClick={() => setModalOpen(false)}
                className="rounded-full border border-[#D4D4D8] px-3 py-1 text-xs font-semibold text-[#52525B] hover:border-[#0C0C0E] hover:text-[#0C0C0E] disabled:opacity-60"
              >
                Close
              </button>
            </div>

            <form onSubmit={handleSaveListing} className="mt-5 space-y-4">
              {formError && <ErrorMessage message={formError} />}

              <div>
                <label htmlFor="listing-title" className="block text-xs font-semibold text-[#0C0C0E]">
                  Title *
                </label>
                <input
                  id="listing-title"
                  type="text"
                  maxLength={150}
                  value={form.title}
                  onChange={(e) => handleFormChange('title', e.target.value)}
                  placeholder="e.g., Covered Bay near Indiranagar Metro"
                  required
                  className="mt-1 w-full rounded-xl border border-[#D4D4D8] bg-white px-3.5 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
                />
              </div>

              <div>
                <label htmlFor="listing-desc" className="block text-xs font-semibold text-[#0C0C0E]">
                  Description
                </label>
                <textarea
                  id="listing-desc"
                  rows={2}
                  maxLength={500}
                  value={form.description}
                  onChange={(e) => handleFormChange('description', e.target.value)}
                  placeholder="Access instructions, gate details, CCTV/covered info..."
                  className="mt-1 w-full rounded-xl border border-[#D4D4D8] bg-white px-3.5 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
                />
              </div>

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div>
                  <label htmlFor="listing-address" className="block text-xs font-semibold text-[#0C0C0E]">
                    Address *
                  </label>
                  <input
                    id="listing-address"
                    type="text"
                    maxLength={255}
                    value={form.address}
                    onChange={(e) => handleFormChange('address', e.target.value)}
                    placeholder="100 Feet Road, HAL 2nd Stage"
                    required
                    className="mt-1 w-full rounded-xl border border-[#D4D4D8] bg-white px-3.5 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor="listing-city" className="block text-xs font-semibold text-[#0C0C0E]">
                    City *
                  </label>
                  <input
                    id="listing-city"
                    type="text"
                    maxLength={80}
                    value={form.city}
                    onChange={(e) => handleFormChange('city', e.target.value)}
                    placeholder="Bengaluru"
                    required
                    className="mt-1 w-full rounded-xl border border-[#D4D4D8] bg-white px-3.5 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
                  />
                </div>
              </div>

              <div className="space-y-2">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="text-xs font-semibold text-[#52525B]">Coordinates</span>
                  <button
                    type="button"
                    disabled={locating || saving}
                    onClick={handleUseCurrentLocation}
                    className="rounded-full border border-[#D4D4D8] bg-white px-3.5 py-1 text-xs font-semibold text-[#0C0C0E] transition-colors hover:border-[#0C0C0E] disabled:opacity-60"
                  >
                    {locating ? 'Detecting location...' : 'Use my current location'}
                  </button>
                </div>

                <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                  <div>
                    <label htmlFor="listing-lat" className="block text-xs font-semibold text-[#0C0C0E]">
                      Latitude (-90 to 90) *
                    </label>
                    <input
                      id="listing-lat"
                      type="number"
                      step="any"
                      min="-90"
                      max="90"
                      value={form.latitude}
                      onChange={(e) => handleFormChange('latitude', e.target.value)}
                      placeholder="12.9784"
                      required
                      className="mt-1 w-full rounded-xl border border-[#D4D4D8] bg-white px-3.5 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
                    />
                  </div>

                  <div>
                    <label htmlFor="listing-lng" className="block text-xs font-semibold text-[#0C0C0E]">
                      Longitude (-180 to 180) *
                    </label>
                    <input
                      id="listing-lng"
                      type="number"
                      step="any"
                      min="-180"
                      max="180"
                      value={form.longitude}
                      onChange={(e) => handleFormChange('longitude', e.target.value)}
                      placeholder="77.6408"
                      required
                      className="mt-1 w-full rounded-xl border border-[#D4D4D8] bg-white px-3.5 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
                    />
                  </div>
                </div>

                {locationNote && (
                  <p className="text-xs text-green-700" role="status">
                    {locationNote}
                  </p>
                )}
                {locationError && (
                  <p className="text-xs text-red-700" role="alert">
                    {locationError}
                  </p>
                )}
              </div>

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div>
                  <label htmlFor="listing-vehicle" className="block text-xs font-semibold text-[#0C0C0E]">
                    Vehicle Type *
                  </label>
                  <select
                    id="listing-vehicle"
                    value={form.vehicleType}
                    onChange={(e) => handleFormChange('vehicleType', e.target.value)}
                    className="mt-1 w-full rounded-xl border border-[#D4D4D8] bg-white px-3.5 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
                  >
                    {VEHICLE_TYPES.map((vt) => (
                      <option key={vt} value={vt}>
                        {vehicleLabel(vt)}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label htmlFor="listing-price" className="block text-xs font-semibold text-[#0C0C0E]">
                    Price per Hour (₹) *
                  </label>
                  <input
                    id="listing-price"
                    type="number"
                    step="0.01"
                    min="1"
                    max="99999"
                    value={form.pricePerHour}
                    onChange={(e) => handleFormChange('pricePerHour', e.target.value)}
                    placeholder="60"
                    required
                    className="mt-1 w-full rounded-xl border border-[#D4D4D8] bg-white px-3.5 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <label htmlFor="listing-photo" className="block text-xs font-semibold text-[#0C0C0E]">
                  Photo URL (optional)
                </label>
                <input
                  id="listing-photo"
                  type="url"
                  maxLength={500}
                  value={form.photoUrl}
                  onChange={(e) => handleFormChange('photoUrl', e.target.value)}
                  placeholder="https://example.com/parking-bay.jpg"
                  className="mt-1 w-full rounded-xl border border-[#D4D4D8] bg-white px-3.5 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
                />
              </div>

              <div>
                <div className="flex items-center justify-between gap-2">
                  <label
                    htmlFor="listing-parking-details"
                    className="block text-xs font-semibold text-[#0C0C0E]"
                  >
                    Parking details (optional)
                  </label>
                  <span className="tabular-nums text-[11px] text-[#71717A]">
                    {form.parkingDetails.length}/200
                  </span>
                </div>
                <textarea
                  id="listing-parking-details"
                  rows={2}
                  maxLength={200}
                  value={form.parkingDetails}
                  onChange={(e) => handleFormChange('parkingDetails', e.target.value)}
                  placeholder="e.g. Covered, fits sedan and SUV, height limit 2 m"
                  className="mt-1 w-full rounded-xl border border-[#D4D4D8] bg-white px-3.5 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
                />
              </div>

              <div className="flex items-center justify-end gap-3 border-t border-[#F4F4F5] pt-4">
                <button
                  type="button"
                  disabled={saving}
                  onClick={() => setModalOpen(false)}
                  className="rounded-full border border-[#D4D4D8] bg-white px-4 py-2 text-xs font-semibold text-[#0C0C0E] transition-colors hover:border-[#0C0C0E] disabled:opacity-60"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-full bg-[#E04826] px-5 py-2 text-xs font-semibold text-white transition-colors hover:bg-[#C63A1B] disabled:opacity-60"
                >
                  {saving ? 'Saving...' : editingListing ? 'Save Changes' : 'Create Listing'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deactivateTarget)}
        title="Deactivate listing?"
        message={
          deactivateTarget
            ? `Deactivating "${deactivateTarget.title}" will remove it from driver search results. This action cannot be undone from the dashboard.`
            : ''
        }
        confirmLabel="Deactivate"
        danger
        loading={deactivating}
        onConfirm={handleConfirmDeactivate}
        onCancel={() => setDeactivateTarget(null)}
      />
    </div>
  )
}
