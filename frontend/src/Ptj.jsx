import { useEffect, useState } from 'react'
import { api, tripPeriod, inNext7Days } from './api'
import TopBar from './TopBar'
import NavIcon from './NavIcon'
import { rowProps } from './rows'

const tripDates = b => (b.endDate === b.eventDate ? b.eventDate : `${b.eventDate} to ${b.endDate}`)

// Once PTj has approved a booking it shows as Approved, whatever happens later
function statusOf(b, me) {
  if (b.tripStatus === 'CANCELLED') return ['CANCELLED', 'Cancelled']
  if (b.status === 'PENDING') return ['PENDING', 'Pending']
  if (b.status === 'REJECTED' && b.rejectedBy === me) return ['REJECTED', 'Rejected']
  return ['APPROVED', 'Approved']
}

function BookingTable({ title, bookings, me, onSelect, action, empty }) {
  return (
    <div className="panel">
      <div className="panel-head"><h3>{title}</h3>{action}</div>
      <table>
        <thead>
          <tr><th>Booking ID</th><th>Event / destination</th><th>Trip date</th><th>Status</th></tr>
        </thead>
        <tbody>
          {bookings.map(b => (
            <tr key={b.bookingID} {...rowProps(() => onSelect(b))}>
              <td><b>{b.bookingID}</b></td>
              <td>{b.eventName} / {b.destination}</td>
              <td>{tripDates(b)}</td>
              <td><span className={`badge ${statusOf(b, me)[0]}`}>{statusOf(b, me)[1]}</span></td>
            </tr>
          ))}
          {bookings.length === 0 && (
            <tr><td colSpan="4" className="empty">{empty}</td></tr>
          )}
        </tbody>
      </table>
      <footer>Showing {bookings.length} records</footer>
    </div>
  )
}

function Review({ booking: b, me, onBack, onDone }) {
  const pending = b.status === 'PENDING'
  const [style, label] = statusOf(b, me)
  const [rejecting, setRejecting] = useState(false)
  const [reason, setReason] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function send(approve) {
    setBusy(true)
    setError('')
    try {
      await api(`/bookings/${b.bookingID}/ptj-review`, {
        method: 'POST',
        body: { approve, reason: approve ? null : reason },
      })
      onDone(approve
        ? `Booking ${b.bookingID} approved and sent to the Transport Officer.`
        : `Booking ${b.bookingID} rejected.`)
    } catch (err) {
      setError(err.message)
      setBusy(false)
    }
  }

  const field = (label, value, className) => (
    <div className={className}><dt>{label}</dt><dd>{value}</dd></div>
  )

  return (
    <>
      <div className="page-head split">
        <div>
          <p className="eyebrow">Booking / {b.bookingID}</p>
          <h2>{pending ? 'Review booking' : 'Booking details'}</h2>
        </div>
        <span className={`badge ${style}`}>{label}</span>
      </div>
      <div className="review">
        <section className="card">
          <h3>Event and trip details</h3>
          <dl className="details">
            {field('Event name', b.eventName, 'wide')}
            {field('Event description', b.eventDetails, 'wide')}
            {field('Trip date and time', tripPeriod(b), 'divide')}
            {field('Expected participants', b.expectedParticipants, 'divide')}
            {field('Destination', b.destination)}
            {field('Pickup location', b.pickupLocation)}
            {field('Requested by', b.applicant, 'wide divide')}
            {b.status === 'REJECTED' && field(
              b.rejectedBy === me ? 'Rejection reason' : 'Later rejected by the Transport Officer',
              b.rejectionReason, 'wide divide')}
          </dl>
        </section>
        {pending && (
        <aside>
          <section className="card highlight stage">
            <h3>Review stage</h3>
            <dl>
              <dt>Pusat Tanggungjawab</dt><dd>Awaiting your decision</dd>
              <dt>Transport Office</dt><dd>Not yet forwarded</dd>
            </dl>
          </section>
          <section className="card">
            <h3>Decision</h3>
            <div className="actions">
              <button className="secondary" disabled={busy} onClick={() => setRejecting(true)}>Reject</button>
              <button disabled={busy} onClick={() => send(true)}>Approve</button>
            </div>
            {error && !rejecting && <p className="error" role="alert">{error}</p>}
          </section>
        </aside>
        )}
      </div>
      <button className="secondary back" onClick={onBack}>Back</button>

      {rejecting && (
        <div className="overlay">
          <div className="modal" role="dialog" aria-modal="true" aria-labelledby="reject-title">
            <h3 id="reject-title">Reject booking</h3>
            <label>Rejection reason *
              <textarea rows="3" maxLength="255" autoFocus placeholder="Enter your reason"
                value={reason} onChange={e => setReason(e.target.value)} />
            </label>
            <div className="actions">
              <button className="secondary" onClick={() => setRejecting(false)}>Go back</button>
              <button disabled={busy || !reason.trim()} onClick={() => send(false)}>Reject booking</button>
            </div>
            {error && <p className="error" role="alert">{error}</p>}
          </div>
        </div>
      )}
    </>
  )
}

export default function Ptj({ user, brand, onLogout }) {
  const [page, setPage] = useState('Dashboard')
  const [selected, setSelected] = useState(null)
  const [bookings, setBookings] = useState([])
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [pendingOnly, setPendingOnly] = useState(false)

  function load() {
    api('/bookings/department')
      .then(data => { setBookings([...data].sort((a, b) => b.eventDate.localeCompare(a.eventDate))); setError('') })
      .catch(err => setError(err.message))
  }
  useEffect(load, [])

  function go(next) {
    setPage(next)
    setSelected(null)
    setMessage('')
    load()
  }

  function review(booking) {
    setPage('Booking')
    setMessage('')
    setSelected(booking)
  }

  function done(text) {
    go('Booking')
    setMessage(text)
  }

  const today = new Date().toLocaleDateString('en-CA')
  const pending = bookings.filter(b => b.status === 'PENDING')
  const shown = page === 'Dashboard' ? bookings.filter(inNext7Days) : bookings
  const waiting = shown.filter(b => b.status === 'PENDING')
  // A rejection by someone else means this PTj had already approved it
  const rejected = shown.filter(b => b.status === 'REJECTED' && b.rejectedBy === user.name)
  const approved = shown.length - waiting.length - rejected.length
  const upcoming = shown.filter(b => b.tripStatus && b.tripStatus !== 'CANCELLED' && b.eventDate >= today)
  const stats = [['Pending review', waiting.length], ['Approved', approved], ['Rejected', rejected.length], ['Upcoming trips', upcoming.length]]

  return (
    <div className="shell">
      <aside className="sidebar">
        {brand}
        <h2>Workspace</h2>
        <nav>
          {['Dashboard', 'Booking'].map(item => (
            <button key={item} className={page === item ? 'active' : ''} onClick={() => go(item)}><NavIcon name={item} />{item}</button>
          ))}
        </nav>
        <footer>Universiti Malaysia Terengganu</footer>
      </aside>
      <div className="main">
        <TopBar title={selected ? 'Booking Details' : page} user={user} role="Pusat Tanggungjawab" onLogout={onLogout}
          onOpen={id => {
            const found = bookings.find(b => b.bookingID === id)
            found ? review(found) : go('Booking')
          }} />
        <main className="content">
          {selected ? (
            <Review booking={selected} me={user.name} onBack={() => go('Booking')} onDone={done} />
          ) : (
            <>
              <div className="page-head">
                <p className="eyebrow">Pusat Tanggungjawab</p>
                <h2>{page === 'Dashboard' ? `Welcome, ${user.name}` : 'Bookings'}</h2>
              </div>
              {message && <p className="success" role="status">{message}</p>}
              {error && <p className="error" role="alert">{error}</p>}
              {page === 'Dashboard' ? (
                <>
                  <div className="stats">
                    {stats.map(([label, value], i) => (
                      <div className={i ? 'card' : 'card highlight'} key={label}>{label}<strong>{value}</strong></div>
                    ))}
                  </div>
                  <BookingTable title="Requests in the next 7 days" bookings={waiting} me={user.name} onSelect={review}
                    empty="No requests are waiting for your review."
                    action={<button className="secondary" onClick={() => go('Booking')}>View all bookings</button>} />
                </>
              ) : (
                <BookingTable title={pendingOnly ? 'Pending bookings' : 'All bookings'} me={user.name} onSelect={review}
                  bookings={pendingOnly ? pending : bookings} empty="No bookings to show."
                  action={
                    <button onClick={() => setPendingOnly(!pendingOnly)}>
                      {pendingOnly ? 'View all bookings' : 'View pending'}
                    </button>
                  } />
              )}
            </>
          )}
        </main>
      </div>
    </div>
  )
}
