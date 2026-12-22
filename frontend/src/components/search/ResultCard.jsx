import { useState } from 'react'
import { Link } from 'react-router-dom'
import { formatDistance, formatPrice, vehicleLabel } from '../../utils/format'

export default function ResultCard({ listing, selected, onSelect, searchWindow, cardRef }) {
  const [imgFailed, setImgFailed] = useState(false)

  const durationText =
    listing.durationHours === 1
      ? '1 hr'
      : `${Number(listing.durationHours)} hrs`

  const bookingUrl = `/listings/${listing.id}?date=${encodeURIComponent(searchWindow.date)}&startTime=${encodeURIComponent(searchWindow.startTime)}&endTime=${encodeURIComponent(searchWindow.endTime)}`

  return (
    <article
      ref={cardRef}
      onClick={() => onSelect(listing.id)}
      className={`group cursor-pointer overflow-hidden rounded-2xl border bg-white transition-all ${
        selected
          ? 'border-[#E04826] ring-2 ring-[#E04826]'
          : 'border-[#E4E4E7] hover:border-[#0C0C0E]'
      }`}
    >
      <div className="aspect-video w-full overflow-hidden bg-[#F2F1ED]">
        {listing.photoUrl && !imgFailed ? (
          <img
            src={listing.photoUrl}
            alt={listing.title}
            onError={() => setImgFailed(true)}
            className="h-full w-full object-cover transition-transform duration-300 group-hover:scale-[1.02]"
          />
        ) : (
          <div className="flex h-full w-full items-center justify-center bg-[#F2F1ED] font-display text-4xl text-[#71717A]">
            P
          </div>
        )}
      </div>

      <div className="p-4 sm:p-5">
        <div className="flex items-start justify-between gap-2">
          <h3 className="font-display text-2xl leading-snug text-[#0C0C0E]">{listing.title}</h3>
          <span className="shrink-0 rounded-full border border-[#E4E4E7] bg-[#FAFAF8] px-2.5 py-0.5 text-[11px] font-semibold text-[#52525B]">
            {vehicleLabel(listing.vehicleType)}
          </span>
        </div>

        <p className="mt-1 text-sm text-[#52525B]">
          {listing.address}, {listing.city}
        </p>
        {listing.parkingDetails && (
          <p className="mt-1 truncate text-xs text-[#71717A]">{listing.parkingDetails}</p>
        )}

        <div className="tabular-nums mt-3 flex items-center justify-between text-sm">
          <span className="font-semibold text-[#0C0C0E]">
            {formatPrice(listing.pricePerHour)}/hr
          </span>
          <span className="text-[#52525B]">{formatDistance(listing.distanceKm)}</span>
        </div>

        <div className="mt-4 flex items-center justify-between border-t border-[#E4E4E7] pt-3.5">
          <div>
            <p className="text-xs text-[#71717A]">Estimated total ({durationText})</p>
            <p className="tabular-nums text-lg font-bold text-[#0C0C0E]">
              {formatPrice(listing.estimatedTotal)}
            </p>
          </div>

          <Link
            to={bookingUrl}
            onClick={(e) => e.stopPropagation()}
            className="rounded-full bg-[#0C0C0E] px-5 py-2 text-xs font-semibold text-white transition-colors hover:bg-[#E04826]"
          >
            Book
          </Link>
        </div>
      </div>
    </article>
  )
}
