const IST_OFFSET_MS = 330 * 60 * 1000

function istShiftedDate(nowMs = Date.now()) {
  return new Date(nowMs + IST_OFFSET_MS)
}

export function toLocalDateString(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

export function toIstDateString(nowMs = Date.now()) {
  const d = istShiftedDate(nowMs)
  const year = d.getUTCFullYear()
  const month = String(d.getUTCMonth() + 1).padStart(2, '0')
  const day = String(d.getUTCDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

export function todayString(nowMs = Date.now()) {
  return toIstDateString(nowMs)
}

export function tomorrowString(nowMs = Date.now()) {
  return toIstDateString(nowMs + 24 * 60 * 60 * 1000)
}

export function currentIstTimeString(nowMs = Date.now()) {
  const d = istShiftedDate(nowMs)
  const hours = String(d.getUTCHours()).padStart(2, '0')
  const minutes = String(d.getUTCMinutes()).padStart(2, '0')
  return `${hours}:${minutes}`
}

function toMinutes(timeStr) {
  const [h, m] = timeStr.split(':').map(Number)
  return h * 60 + m
}

export function validateIstWindow(date, startTime, endTime, nowMs = Date.now()) {
  const todayIst = todayString(nowMs)
  if (!date || date < todayIst) {
    return 'Date cannot be in the past.'
  }
  if (!startTime || !endTime) {
    return 'Please select both start and end times.'
  }
  if (date === todayIst && startTime < currentIstTimeString(nowMs)) {
    return 'Start time cannot be in the past.'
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

export function formatPrice(n) {
  const num = Number(n)
  if (Number.isNaN(num)) return '₹0'
  const isWhole = Math.abs(num % 1) < 1e-9
  const formatted = new Intl.NumberFormat('en-IN', {
    minimumFractionDigits: isWhole ? 0 : 2,
    maximumFractionDigits: 2,
  }).format(num)
  return `₹${formatted}`
}

export function formatDistance(km) {
  const num = Number(km)
  if (!num || num === 0) return 'Here'
  return `${Number(num.toFixed(2))} km`
}

export function vehicleLabel(type) {
  switch (type) {
    case 'BIKE':
      return 'Bike'
    case 'CAR':
      return 'Car'
    case 'SUV':
      return 'SUV'
    default:
      return type || ''
  }
}

export function parseDateTime(str) {
  if (!str) return { date: '', time: '' }
  const [date = '', timePart = ''] = String(str).split('T')
  return { date, time: timePart.slice(0, 5) }
}

export function parseIstDateTimeMs(str) {
  if (!str) return null
  const raw = String(str).trim()
  if (/([zZ]|[+-]\d{2}:?\d{2})$/.test(raw)) {
    const parsed = Date.parse(raw)
    return Number.isNaN(parsed) ? null : parsed
  }
  const match = raw.match(/^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2})(?:\.(\d+))?)?$/)
  if (!match) return null
  const [, year, month, day, hour, minute, second = '0', frac = '0'] = match
  const msPart = Number(frac.slice(0, 3).padEnd(3, '0'))
  return (
    Date.UTC(
      Number(year),
      Number(month) - 1,
      Number(day),
      Number(hour),
      Number(minute),
      Number(second),
      msPart,
    ) - IST_OFFSET_MS
  )
}

export function formatDateLong(dateStr) {
  if (!dateStr) return ''
  const [year, month, day] = dateStr.split('-').map(Number)
  const d = new Date(Date.UTC(year, month - 1, day) - IST_OFFSET_MS)
  return new Intl.DateTimeFormat('en-GB', {
    timeZone: 'Asia/Kolkata',
    weekday: 'short',
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  }).format(d)
}

export function formatTimeShort(str) {
  if (!str) return ''
  return String(str).slice(0, 5)
}

export function durationHours(startTime, endTime) {
  if (!startTime || !endTime) return 0
  const [sh, sm] = startTime.split(':').map(Number)
  const [eh, em] = endTime.split(':').map(Number)
  const diffMins = (eh * 60 + em) - (sh * 60 + sm)
  return Math.round((diffMins / 60) * 100) / 100
}
