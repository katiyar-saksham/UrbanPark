import { useState } from 'react'
import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

export default function Navbar() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [menuOpen, setMenuOpen] = useState(false)

  const handleLogout = () => {
    logout()
    setMenuOpen(false)
    navigate('/login')
  }

  const closeMenu = () => setMenuOpen(false)

  const navLinkClass = ({ isActive }) =>
    `text-sm font-medium transition-colors ${
      isActive ? 'text-[#E04826]' : 'text-[#52525B] hover:text-[#0C0C0E]'
    }`

  return (
    <header className="sticky top-0 z-40 border-b border-[#E4E4E7] bg-[#FAFAF8]/95 backdrop-blur-xs">
      <div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-3.5 sm:px-6">
        <Link to="/" onClick={closeMenu} className="flex items-center gap-2.5 group">
          <svg
            width="24"
            height="24"
            viewBox="0 0 24 24"
            fill="none"
            aria-hidden="true"
            className="text-[#0C0C0E] transition-transform duration-200 group-hover:scale-105"
          >
            <rect x="2" y="2" width="20" height="20" rx="5" stroke="currentColor" strokeWidth="1.75" />
            <path
              d="M9 16.5V7.5H13C14.6569 7.5 16 8.84315 16 10.5C16 12.1569 14.6569 13.5 13 13.5H9"
              stroke="currentColor"
              strokeWidth="1.75"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
            <circle cx="17.5" cy="6.5" r="1.5" fill="#E04826" />
          </svg>
          <span className="font-display text-2xl leading-none text-[#0C0C0E]">UrbanPark</span>
        </Link>

        <button
          type="button"
          onClick={() => setMenuOpen((prev) => !prev)}
          className="inline-flex items-center gap-1.5 rounded-full border border-[#D4D4D8] bg-white px-3.5 py-1.5 text-xs font-medium text-[#0C0C0E] hover:border-[#0C0C0E] md:hidden"
          aria-label="Toggle navigation menu"
          aria-expanded={menuOpen}
        >
          <svg width="15" height="15" viewBox="0 0 16 16" fill="none" aria-hidden="true">
            {menuOpen ? (
              <path d="M4 4L12 12M12 4L4 12" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
            ) : (
              <path d="M2.5 5H13.5M2.5 11H13.5" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
            )}
          </svg>
          <span>{menuOpen ? 'Close' : 'Menu'}</span>
        </button>

        <nav className="hidden items-center gap-7 md:flex">
          {!user && (
            <>
              <NavLink to="/search" className={navLinkClass}>
                Search
              </NavLink>
              <NavLink to="/login" className={navLinkClass}>
                Login
              </NavLink>
              <Link
                to="/register"
                className="rounded-full bg-[#0C0C0E] px-4 py-2 text-xs font-semibold tracking-wide text-white transition-colors hover:bg-[#E04826]"
              >
                Register
              </Link>
            </>
          )}

          {user?.role === 'DRIVER' && (
            <>
              <NavLink to="/search" className={navLinkClass}>
                Search
              </NavLink>
              <NavLink to="/my-bookings" className={navLinkClass}>
                My Bookings
              </NavLink>
              <span className="h-4 w-px bg-[#E4E4E7]" aria-hidden="true" />
              <span className="text-sm font-medium text-[#0C0C0E]">{user.name}</span>
              <button
                type="button"
                onClick={handleLogout}
                className="rounded-full border border-[#D4D4D8] bg-white px-3.5 py-1.5 text-xs font-medium text-[#0C0C0E] transition-colors hover:border-[#0C0C0E]"
              >
                Logout
              </button>
            </>
          )}

          {user?.role === 'OWNER' && (
            <>
              <NavLink to="/owner/listings" className={navLinkClass}>
                My Listings
              </NavLink>
              <NavLink to="/owner/bookings" className={navLinkClass}>
                Bookings
              </NavLink>
              <NavLink to="/owner/earnings" className={navLinkClass}>
                Earnings
              </NavLink>
              <span className="h-4 w-px bg-[#E4E4E7]" aria-hidden="true" />
              <span className="text-sm font-medium text-[#0C0C0E]">{user.name}</span>
              <button
                type="button"
                onClick={handleLogout}
                className="rounded-full border border-[#D4D4D8] bg-white px-3.5 py-1.5 text-xs font-medium text-[#0C0C0E] transition-colors hover:border-[#0C0C0E]"
              >
                Logout
              </button>
            </>
          )}
        </nav>
      </div>

      {menuOpen && (
        <div className="border-t border-[#E4E4E7] bg-white px-4 py-4 md:hidden">
          <div className="flex flex-col gap-3">
            {!user && (
              <>
                <NavLink to="/search" onClick={closeMenu} className={navLinkClass}>
                  Search
                </NavLink>
                <NavLink to="/login" onClick={closeMenu} className={navLinkClass}>
                  Login
                </NavLink>
                <Link
                  to="/register"
                  onClick={closeMenu}
                  className="mt-1 inline-flex w-fit rounded-full bg-[#0C0C0E] px-4 py-2 text-xs font-semibold text-white"
                >
                  Register
                </Link>
              </>
            )}

            {user?.role === 'DRIVER' && (
              <>
                <span className="text-xs font-medium text-[#71717A]">{user.name}</span>
                <NavLink to="/search" onClick={closeMenu} className={navLinkClass}>
                  Search
                </NavLink>
                <NavLink to="/my-bookings" onClick={closeMenu} className={navLinkClass}>
                  My Bookings
                </NavLink>
                <button
                  type="button"
                  onClick={handleLogout}
                  className="mt-1 w-fit rounded-full border border-[#D4D4D8] px-3.5 py-1.5 text-xs font-medium text-[#0C0C0E]"
                >
                  Logout
                </button>
              </>
            )}

            {user?.role === 'OWNER' && (
              <>
                <span className="text-xs font-medium text-[#71717A]">{user.name}</span>
                <NavLink to="/owner/listings" onClick={closeMenu} className={navLinkClass}>
                  My Listings
                </NavLink>
                <NavLink to="/owner/bookings" onClick={closeMenu} className={navLinkClass}>
                  Bookings
                </NavLink>
                <NavLink to="/owner/earnings" onClick={closeMenu} className={navLinkClass}>
                  Earnings
                </NavLink>
                <button
                  type="button"
                  onClick={handleLogout}
                  className="mt-1 w-fit rounded-full border border-[#D4D4D8] px-3.5 py-1.5 text-xs font-medium text-[#0C0C0E]"
                >
                  Logout
                </button>
              </>
            )}
          </div>
        </div>
      )}
    </header>
  )
}
