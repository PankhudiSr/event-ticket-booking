import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';

const linkClass = ({ isActive }) =>
  `rounded-lg px-3 py-1.5 text-sm font-medium transition ${
    isActive ? 'bg-white/10 text-white' : 'text-slate-400 hover:text-white'
  }`;

export default function Navbar() {
  const { user, isAdmin, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <header className="sticky top-0 z-30 border-b border-white/5 bg-slate-950/70 backdrop-blur">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3 sm:px-6">
        <NavLink to="/" className="flex items-center gap-2 font-display text-lg font-bold tracking-tight">
          <span className="grid h-8 w-8 place-items-center rounded-lg bg-gradient-to-br from-violet-500 to-fuchsia-500 text-white shadow-glow">
            ★
          </span>
          EventHub
        </NavLink>

        <nav className="flex flex-wrap items-center gap-1">
          {user ? (
            <>
              <NavLink to="/" end className={linkClass}>
                Events
              </NavLink>
              <NavLink to="/bookings" className={linkClass}>
                My bookings
              </NavLink>
              {isAdmin && (
                <NavLink to="/admin" className={linkClass}>
                  Manage events
                </NavLink>
              )}
              <span className="mx-2 hidden h-5 w-px bg-white/10 sm:block" />
              <span className="hidden text-sm text-slate-400 sm:inline">
                {user.name}
                {isAdmin && (
                  <span className="ml-2 rounded-full bg-fuchsia-500/20 px-2 py-0.5 text-[10px] font-semibold uppercase text-fuchsia-300">
                    admin
                  </span>
                )}
              </span>
              <button type="button" onClick={handleLogout} className="btn-ghost ml-1 !px-3 !py-1.5">
                Log out
              </button>
            </>
          ) : (
            <>
              <NavLink to="/login" className={linkClass}>
                Log in
              </NavLink>
              <NavLink to="/register" className="btn-primary ml-1 !px-3.5 !py-1.5">
                Sign up
              </NavLink>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
