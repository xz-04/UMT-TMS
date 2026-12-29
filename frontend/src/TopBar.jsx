import { useEffect, useRef, useState } from 'react'
import { api } from './api'

function Notifications({ items, error, onClose, onOpen }) {
  return (
    <aside className="drawer">
      <header><h3>Notifications</h3><button className="secondary" onClick={onClose}>Close</button></header>
      {error && <p className="error">{error}</p>}
      {items?.length === 0 && <p className="empty">No notifications yet.</p>}
      {items?.map((n, i) => (
        <button className="note" key={i} onClick={() => {
          onClose()
          onOpen(n.message.match(/\bB[0-9A-F]{9}\b/)?.[0], n.type)
        }}>
          <span className={`badge ${n.type === 'Rejection' ? 'REJECTED' : n.type === 'Approval' ? 'APPROVED' : 'ASSIGNED'}`}>{n.type}</span>
          <p>{n.message}</p>
          <small>{new Date(n.dateTime).toLocaleString('en-MY')}</small>
        </button>
      ))}
    </aside>
  )
}

export default function TopBar({ title, user, role, onLogout, onOpen }) {
  const [menu, setMenu] = useState(false)
  const [notes, setNotes] = useState(false)
  const profile = useRef(null)
  const [items, setItems] = useState(null)
  const [error, setError] = useState('')

  // Remembers, per user and browser, the newest notification already opened
  const seenKey = `seen-notification:${user.staffID ?? user.name}`
  const [seen, setSeen] = useState(() => {
    try { return localStorage.getItem(seenKey) ?? '' } catch { return '' }
  })
  const newest = items?.reduce((max, n) => (n.dateTime > max ? n.dateTime : max), '') ?? ''
  const unread = newest > seen

  // check for new notifications every 30 seconds, and whenever the panel opens
  useEffect(() => {
    const load = () => api('/notifications')
      .then(data => { setItems(data); setError('') })
      .catch(err => setError(err.message))
    load()
    const timer = setInterval(load, 30000)
    return () => clearInterval(timer)
  }, [notes])

  useEffect(() => {
    if (!notes || !unread) return
    setSeen(newest)
    try { localStorage.setItem(seenKey, newest) } catch { /* storage blocked */ }
  }, [notes, unread, newest, seenKey])

  // Close the profile menu when the user clicks elsewhere
  useEffect(() => {
    const close = e => { if (!profile.current.contains(e.target)) setMenu(false) }
    document.addEventListener('pointerdown', close)
    return () => document.removeEventListener('pointerdown', close)
  }, [])

  return (
    <header className="topbar">
      <h1>{title}</h1>
      <div className="user">
        <div className="profile" ref={profile}>
          <button className="avatar" aria-label="Account menu" aria-expanded={menu} onClick={() => setMenu(!menu)}>
            {user.name[0]}
          </button>
          {menu && (
            <div className="menu"><button className="secondary" onClick={onLogout}>Log out</button></div>
          )}
        </div>
        <div><b>{user.name}</b><small>{role}</small></div>
        <button className="bell" aria-label={unread ? 'Notifications, unread' : 'Notifications'} onClick={() => setNotes(true)}>
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9" />
            <path d="M10.3 21a1.9 1.9 0 0 0 3.4 0" />
          </svg>
          {unread && <span className="dot" />}
        </button>
      </div>
      {notes && <Notifications items={items} error={error} onClose={() => setNotes(false)} onOpen={onOpen} />}
    </header>
  )
}
