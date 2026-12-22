import { Link } from 'react-router-dom'

export default function Footer() {
  return (
    <footer className="border-t border-[#27272A] bg-[#0C0C0E] text-white">
      <div className="mx-auto flex max-w-6xl flex-col gap-6 px-4 py-10 sm:flex-row sm:items-center sm:justify-between sm:px-6">
        <div>
          <Link to="/" className="font-display text-2xl text-white">
            UrbanPark
          </Link>
          <p className="mt-1 text-xs text-[#A1A1AA]">
            Peer-to-peer city parking across Delhi NCR.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-6 text-xs text-[#A1A1AA]">
          <Link to="/search" className="transition-colors hover:text-white">
            Find parking
          </Link>
          <Link to="/register" className="transition-colors hover:text-white">
            List your spot
          </Link>
          <Link to="/login" className="transition-colors hover:text-white">
            Sign in
          </Link>
        </div>
      </div>
    </footer>
  )
}
