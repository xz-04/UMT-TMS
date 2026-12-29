import { useState } from 'react'
import { api, setCredentials } from './api'
import TransportOfficer from './TransportOfficer'
import Staff from './Staff'
import Ptj from './Ptj'

const ROLES = {
  STAFF: 'Registered UMT Staff',
  PTJ: 'Pusat Tanggungjawab',
  TRANSPORT_OFFICER: 'Transport Officer',
  DRIVER: 'Driver',
}

function Brand({ subtitle }) {
  return (
    <div className="brand">
      <span className="logo">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#fff" strokeWidth="2">
          <rect x="4" y="3" width="16" height="15" rx="3" />
          <path d="M4 11h16M8 15h.01M16 15h.01M7 18v3M17 18v3" />
        </svg>
      </span>
      <div>
        <strong>UMT-TMS</strong>
        <small>{subtitle}</small>
      </div>
    </div>
  )
}

function Login({ onLogin }) {
  const [error, setError] = useState('')

  async function submit(e) {
    e.preventDefault()
    const form = new FormData(e.target)
    setCredentials(form.get('username'), form.get('password'))
    try {
      onLogin(await api('/me'))
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="login-page">
      <form className="login-card" onSubmit={submit}>
        <Brand subtitle="UMT Transportation Management System" />
        <h1>Sign in</h1>
        <p className="hint">Use your UMT account to access</p>
        <label>Username
          <input name="username" placeholder="Enter your username" required />
        </label>
        <label>Password
          <input name="password" type="password" placeholder="Enter your password" required />
        </label>
        <button>Sign in</button>
        {error && <p className="error">{error}</p>}
        <footer>Universiti Malaysia Terengganu</footer>
      </form>
    </div>
  )
}

export default function App() {
  const [user, setUser] = useState(null)
  const logout = () => setUser(null)

  if (!user) return <Login onLogin={setUser} />

  const pages = { STAFF: Staff, PTJ: Ptj, TRANSPORT_OFFICER: TransportOfficer }
  const Page = pages[user.role]
  if (Page) {
    return <Page user={user} onLogout={logout} brand={<Brand subtitle="Transport Management" />} />
  }

  return (
    <main className="content">
      <h2>Welcome, {user.name}</h2>
      <p className="hint">{ROLES[user.role]} screens are not built yet.</p>
      <button className="secondary" onClick={logout}>Log out</button>
    </main>
  )
}
