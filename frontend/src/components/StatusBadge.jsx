const BOOKING_STYLES = {
  PENDING: 'border border-amber-300/80 bg-amber-50 text-amber-800',
  CONFIRMED: 'border border-blue-300/80 bg-blue-50 text-blue-800',
  CHECKED_IN: 'border border-indigo-300/80 bg-indigo-50 text-indigo-800',
  COMPLETED: 'border border-green-300/80 bg-green-50 text-green-800',
  CANCELLED: 'border border-zinc-300 bg-zinc-100 text-zinc-700',
}

const PAYMENT_STYLES = {
  UNPAID: 'border border-amber-300/80 bg-amber-50 text-amber-800',
  PAID: 'border border-green-300/80 bg-green-50 text-green-800',
  REFUNDED: 'border border-sky-300/80 bg-sky-50 text-sky-800',
}

const PAYMENT_LABELS = {
  REFUNDED: 'Refunded (simulated)',
}

export default function StatusBadge({ type, value }) {
  const palette = type === 'payment' ? PAYMENT_STYLES : BOOKING_STYLES
  const classes = palette[value] || 'border border-zinc-200 bg-zinc-100 text-zinc-700'
  const label = type === 'payment' ? (PAYMENT_LABELS[value] || value) : value

  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-[11px] font-semibold tracking-wide ${classes}`}
    >
      {label}
    </span>
  )
}
