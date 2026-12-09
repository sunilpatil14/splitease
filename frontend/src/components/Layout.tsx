import { Link, Outlet, useNavigate } from 'react-router-dom'
import { LogOut, Users } from 'lucide-react'
import { useAuth } from '../context/AuthContext'

export function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  function handleLogout() {
    logout()
    navigate('/login')
  }

  return (
    <div className="min-h-screen bg-slate-50">
      <nav className="border-b border-slate-200 bg-white px-6 py-3.5">
        <div className="mx-auto flex max-w-4xl items-center justify-between">
          <Link to="/groups" className="flex items-center gap-1.5 text-lg font-semibold text-indigo-600">
            <Users size={20} />
            SplitEase
          </Link>
          <div className="flex items-center gap-4 text-sm">
            <span className="text-slate-500">{user?.fullName}</span>
            <button
              onClick={handleLogout}
              className="flex items-center gap-1 text-slate-400 hover:text-rose-600"
            >
              <LogOut size={14} /> Log out
            </button>
          </div>
        </div>
      </nav>
      <main className="mx-auto max-w-4xl px-6 py-8">
        <Outlet />
      </main>
    </div>
  )
}
