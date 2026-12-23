import { useEffect, useState } from 'react'
import { todayString, validateIstWindow } from '../../utils/format'

const AREA_PRESETS = [
  { label: 'Greater Noida - Alpha 1', lat: 28.4744, lng: 77.504 },
  { label: 'Greater Noida - Knowledge Park', lat: 28.457, lng: 77.496 },
  { label: 'Noida - Sector 62', lat: 28.627, lng: 77.365 },
  { label: 'New Delhi - Connaught Place', lat: 28.6315, lng: 77.2167 },
  { label: 'Gurugram - Cyber Hub', lat: 28.495, lng: 77.089 },
]

const RADIUS_OPTIONS = [1, 2, 3, 5, 10, 20, 50]

export default function SearchFilters({ params, onApply }) {
  const [date, setDate] = useState(params.date)
  const [startTime, setStartTime] = useState(params.startTime)
  const [endTime, setEndTime] = useState(params.endTime)
  const [radiusKm, setRadiusKm] = useState(String(params.radiusKm))
  const [vehicleType, setVehicleType] = useState(params.vehicleType)
  const [selectedPreset, setSelectedPreset] = useState('')
  const [validationError, setValidationError] = useState('')
  const [locating, setLocating] = useState(false)

  useEffect(() => {
    setDate(params.date)
    setStartTime(params.startTime)
    setEndTime(params.endTime)
    setRadiusKm(String(params.radiusKm))
    setVehicleType(params.vehicleType)
  }, [params.date, params.startTime, params.endTime, params.radiusKm, params.vehicleType])

  const validateWindow = (nextDate, nextStart, nextEnd) =>
    validateIstWindow(nextDate, nextStart, nextEnd)

  const handleSubmit = (e) => {
    e.preventDefault()
    const err = validateWindow(date, startTime, endTime)
    if (err) {
      setValidationError(err)
      return
    }
    setValidationError('')
    onApply({
      lat: params.lat,
      lng: params.lng,
      date,
      startTime,
      endTime,
      radiusKm: Number(radiusKm),
      vehicleType,
    })
  }

  const handlePresetChange = (e) => {
    const idx = e.target.value
    setSelectedPreset(idx)
    if (idx === '') return
    const preset = AREA_PRESETS[Number(idx)]
    if (!preset) return

    const err = validateWindow(date, startTime, endTime)
    if (err) {
      setValidationError(err)
      return
    }
    setValidationError('')
    onApply({
      lat: preset.lat,
      lng: preset.lng,
      date,
      startTime,
      endTime,
      radiusKm: Number(radiusKm),
      vehicleType,
    })
  }

  const handleUseLocation = () => {
    if (!navigator.geolocation) {
      setValidationError('Could not get your location')
      return
    }
    setLocating(true)
    setValidationError('')
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setLocating(false)
        const err = validateWindow(date, startTime, endTime)
        if (err) {
          setValidationError(err)
          return
        }
        onApply({
          lat: Number(pos.coords.latitude.toFixed(4)),
          lng: Number(pos.coords.longitude.toFixed(4)),
          date,
          startTime,
          endTime,
          radiusKm: Number(radiusKm),
          vehicleType,
        })
      },
      () => {
        setLocating(false)
        setValidationError('Could not get your location')
      },
    )
  }

  return (
    <div className="rounded-2xl border border-[#E4E4E7] bg-white p-4 sm:p-5">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#E4E4E7] pb-4">
        <div className="flex flex-wrap items-center gap-3">
          <label htmlFor="area-preset" className="text-xs font-semibold text-[#0C0C0E]">
            Jump to area
          </label>
          <select
            id="area-preset"
            value={selectedPreset}
            onChange={handlePresetChange}
            className="rounded-full border border-[#D4D4D8] bg-[#FAFAF8] px-3.5 py-1.5 text-xs font-medium text-[#0C0C0E] focus:border-[#0C0C0E] focus:outline-none"
          >
            <option value="">Select an area...</option>
            {AREA_PRESETS.map((preset, idx) => (
              <option key={preset.label} value={String(idx)}>
                {preset.label} ({preset.lat.toFixed(4)}, {preset.lng.toFixed(4)})
              </option>
            ))}
          </select>

          <button
            type="button"
            onClick={handleUseLocation}
            disabled={locating}
            className="inline-flex items-center gap-1.5 rounded-full border border-[#D4D4D8] bg-white px-3.5 py-1.5 text-xs font-medium text-[#0C0C0E] transition-colors hover:border-[#0C0C0E] disabled:opacity-60"
          >
            <svg width="13" height="13" viewBox="0 0 16 16" fill="none" aria-hidden="true">
              <circle cx="8" cy="8" r="3" stroke="currentColor" strokeWidth="1.5" />
              <path d="M8 1.5V3.5M8 12.5V14.5M1.5 8H3.5M12.5 8H14.5" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
            </svg>
            <span>{locating ? 'Locating...' : 'Use my location'}</span>
          </button>
        </div>

        <p className="tabular-nums text-xs text-[#71717A]">
          Searching near {Number(params.lat).toFixed(4)}, {Number(params.lng).toFixed(4)}
        </p>
      </div>

      <form onSubmit={handleSubmit} className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-6">
        <div>
          <label htmlFor="search-date" className="block text-xs font-semibold text-[#0C0C0E]">
            Date
          </label>
          <input
            id="search-date"
            type="date"
            min={todayString()}
            value={date}
            onChange={(e) => setDate(e.target.value)}
            className="tabular-nums mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
          />
        </div>

        <div>
          <label htmlFor="search-start" className="block text-xs font-semibold text-[#0C0C0E]">
            Start time
          </label>
          <input
            id="search-start"
            type="time"
            step={1800}
            value={startTime}
            onChange={(e) => setStartTime(e.target.value)}
            className="tabular-nums mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
          />
        </div>

        <div>
          <label htmlFor="search-end" className="block text-xs font-semibold text-[#0C0C0E]">
            End time
          </label>
          <input
            id="search-end"
            type="time"
            step={1800}
            value={endTime}
            onChange={(e) => setEndTime(e.target.value)}
            className="tabular-nums mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
          />
        </div>

        <div>
          <label htmlFor="search-radius" className="block text-xs font-semibold text-[#0C0C0E]">
            Radius
          </label>
          <select
            id="search-radius"
            value={radiusKm}
            onChange={(e) => setRadiusKm(e.target.value)}
            className="tabular-nums mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
          >
            {RADIUS_OPTIONS.map((r) => (
              <option key={r} value={String(r)}>
                {r} km
              </option>
            ))}
          </select>
        </div>

        <div>
          <label htmlFor="search-vehicle" className="block text-xs font-semibold text-[#0C0C0E]">
            Vehicle type
          </label>
          <select
            id="search-vehicle"
            value={vehicleType}
            onChange={(e) => setVehicleType(e.target.value)}
            className="mt-1.5 block w-full rounded-xl border border-[#D4D4D8] bg-[#FAFAF8] px-3 py-2 text-sm text-[#0C0C0E] focus:border-[#0C0C0E] focus:bg-white focus:outline-none"
          >
            <option value="Any">Any</option>
            <option value="BIKE">Bike</option>
            <option value="CAR">Car</option>
            <option value="SUV">SUV</option>
          </select>
        </div>

        <div className="flex items-end">
          <button
            type="submit"
            className="w-full rounded-full bg-[#E04826] px-4 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-[#C63A1B]"
          >
            Search
          </button>
        </div>
      </form>

      {validationError && (
        <p className="mt-3 text-sm font-medium text-red-600" role="alert">
          {validationError}
        </p>
      )}
    </div>
  )
}
