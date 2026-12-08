import { Link, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

export function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  function handleLogout() {
    logout()
    navigate('/login')
  }

  return (
    <div className="min-h-screen">
      <nav className="border-b bg-white px-6 py-4 flex items-center justify-between">
        <Link to="/groups" className="text-xl font-semibold text-indigo-600">
          SplitEase
        </Link>
        <div className="flex items-center gap-4 text-sm text-gray-600">
          <span>{user?.fullName}</span>
          <button onClick={handleLogout} className="text-red-600 hover:underline">
            Log out
          </button>
        </div>
      </nav>
      <main className="mx-auto max-w-4xl px-6 py-8">
        <Outlet />
      </main>
    </div>
  )
}
