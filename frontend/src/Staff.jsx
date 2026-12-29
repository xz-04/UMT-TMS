import { useEffect, useState } from 'react'
import { api, dateTime, inNext7Days } from './api'
import TopBar from './TopBar'
import NavIcon from './NavIcon'
import { rowProps } from './rows'
import { useDrag } from './useDrag'

const tomorrow = () => new Date(Date.now() + 86400000).toLocaleDateString('en-CA')

function statusOf(b) {
  if (b.tripStatus === 'CANCELLED') return ['CANCELLED', 'Cancelled']
  if (b.tripStatus === 'ASSIGNED') return ['ASSIGNED', 'Assigned']
  if (b.status === 'APPROVED') return ['APPROVED', 'Approved']
  if (b.status === 'REJECTED') return ['REJECTED', 'Rejected']
  return ['PENDING', 'Pending']
}

function Badge({ booking }) {
  const [style, label] = statusOf(booking)
  return <span className={`badge ${style}`}>{label}</span>
}

function BookingTable({ title, bookings, onView }) {
  return (
    <div className="panel">
      <h3>{title}</h3>
      <table>
        <thead>
          <tr><th>Booking ID</th><th>Event / destination</th><th>Trip date</th><th>Status</th></tr>
        </thead>
        <tbody>
          {bookings.map(b => (
            <tr key={b.bookingID} {...rowProps(() => onView(b.bookingID))}>
              <td><b>{b.bookingID}</b></td>
              <td>{b.eventName} / {b.destination}</td>
              <td>{b.endDate === b.eventDate ? b.eventDate : `${b.eventDate} to ${b.endDate}`}</td>
              <td><Badge booking={b} /></td>
            </tr>
          ))}
          {bookings.length === 0 && (
            <tr><td colSpan="4" className="empty">No bookings yet. Select New Booking to apply.</td></tr>
          )}
        </tbody>
      </table>
      <footer>Showing {bookings.length} records</footer>
    </div>
  )
}

function NewBooking({ onSaved, onCancel }) {
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [startDate, setStartDate] = useState('')

  async function submit(e) {
    e.preventDefault()
    const body = Object.fromEntries(new FormData(e.target))
    if (`${body.endDate}T${body.endTime}` <= `${body.eventDate}T${body.startTime}`) {
      return setError('Trip end must be after trip start')
    }
    setBusy(true)
    try {
      await api('/bookings', {
        method: 'POST',
        body: { ...body, expectedParticipants: Number(body.expectedParticipants) },
      })
      onSaved()
    } catch (err) {
      setError(err.message)
      setBusy(false)
    }
  }

  const input = (label, name, props) => (
    <label>{label} *<input name={name} required {...props} /></label>
  )

  return (
    <form className="card" onSubmit={submit}>
      <h3>Event details</h3>
      {input('Event name', 'eventName', { maxLength: 100 })}
      <label>Event description *<textarea name="eventDetails" rows="3" maxLength="100" required /></label>
      <div className="row">
        {input('Trip start date', 'eventDate', { type: 'date', min: tomorrow(), onChange: e => setStartDate(e.target.value) })}
        {input('Trip start time', 'startTime', { type: 'time' })}
      </div>
      <div className="row">
        {input('Trip end date', 'endDate', { type: 'date', min: startDate || tomorrow() })}
        {input('Trip end time', 'endTime', { type: 'time' })}
      </div>
      {input('Expected participants', 'expectedParticipants', { type: 'number', min: 1, step: 1 })}
      <div className="row">
        {input('Destination', 'destination', { maxLength: 100 })}
        {input('Pickup location', 'pickupLocation', { maxLength: 100 })}
      </div>
      <div className="actions">
        <button type="button" className="secondary" onClick={onCancel}>Cancel</button>
        <button disabled={busy}>Submit booking</button>
      </div>
      {error && <p className="error" role="alert">{error}</p>}
    </form>
  )
}

function Details({ booking: b, onChanged, onBack }) {
  const [confirming, setConfirming] = useState(false)
  const [count, setCount] = useState(b.actualParticipants ?? '')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const cancelled = b.tripStatus === 'CANCELLED'
  const tripDay = b.eventDate <= new Date().toLocaleDateString('en-CA')
  const started = new Date(`${b.eventDate}T${b.startTime}`) <= new Date()

  async function run(path, options, success) {
    setMessage('')
    setError('')
    try {
      await api(`/bookings/${b.bookingID}/trip${path}`, options)
      setMessage(success)
      onChanged()
    } catch (err) {
      setError(err.message)
    }
    setConfirming(false)
  }

  function save(e) {
    e.preventDefault()
    run('/actual-participants', { method: 'PUT', body: { actualParticipants: Number(count) } },
      'Participant count saved.')
  }

  const field = (label, value, className) => (
    <div className={className}><dt>{label}</dt><dd>{value}</dd></div>
  )

  return (
    <>
      <div className="page-head split">
        <div>
          <p className="eyebrow">My bookings / {b.bookingID}</p>
          <h2>Booking details</h2>
        </div>
        <Badge booking={b} />
      </div>
      {message && <p className="success" role="status">{message}</p>}
      {error && <p className="error" role="alert">{error}</p>}
      <div className="review">
        <section className="card">
          <h3>Event and trip details</h3>
          <dl className="details">
            {field('Event name', b.eventName, 'wide')}
            {field('Event description', b.eventDetails, 'wide')}
            {field('Trip date', `${b.eventDate} ${b.startTime.slice(0, 5)} - ${b.endDate} ${b.endTime.slice(0, 5)}`, 'divide')}
            {field('Expected participants', b.expectedParticipants, 'divide')}
            {field('Destination', b.destination)}
            {field('Pickup location', b.pickupLocation)}
            {field('Requested by', b.applicant, 'wide divide')}
          </dl>
        </section>
        <aside>
          {b.status === 'REJECTED' && (
            <section className="card rejection">
              <h3>Rejection details</h3>
              <dl>{field('Rejected by', b.rejectedBy)}{field('Rejection reason', b.rejectionReason)}</dl>
            </section>
          )}
          {b.allocations.length > 0 && !cancelled && (
            <section className="card highlight stage">
              <h3>Confirmed allocation</h3>
              <dl>
                {b.allocations.map((a, i) => (
                  <div key={i}><dt>{a.plateNo} · {a.vehicleType} · {a.seats} seats</dt><dd>{a.driverName}</dd></div>
                ))}
              </dl>
            </section>
          )}
          {b.tripStatus && !cancelled && (
            <section className="card">
              <h3>Trip actions</h3>
              <form onSubmit={save}>
                <label>Actual number of participants
                  <input type="number" min="1" step="1" required disabled={started}
                    value={count} onChange={e => setCount(e.target.value)} />
                </label>
                <button className="secondary" disabled={started}>Save count</button>
                {b.participantsSubmittedAt && (
                  <p className="hint">Submitted {b.actualParticipants} on {dateTime(b.participantsSubmittedAt)}</p>
                )}
              </form>
              <button className="danger cancel-trip" disabled={tripDay} onClick={() => setConfirming(true)}>
                Cancel trip
              </button>
              {tripDay && <p className="error">Cancellation is no longer allowed on or after the trip day.</p>}
            </section>
          )}
        </aside>
      </div>
      <button className="secondary back" onClick={onBack}>Back to My Bookings</button>
      {confirming && (
        <div className="overlay">
          <div className="modal" role="dialog" aria-modal="true" aria-labelledby="cancel-title">
            <h3 id="cancel-title">Cancel this trip?</h3>
            <p>{b.bookingID}, {b.eventName}, {b.eventDate}. The Transport Officer will be notified. This cannot be undone.</p>
            <div className="actions">
              <button className="secondary" onClick={() => setConfirming(false)}>Keep trip</button>
              <button className="danger" onClick={() => run('/cancel', { method: 'POST' }, 'Trip cancelled.')}>Cancel trip</button>
            </div>
          </div>
        </div>
      )}
    </>
  )
}

function Chatbot() {
  const [open, setOpen] = useState(false)
  const { handlers, moved, place } = useDrag()
  const [text, setText] = useState('')
  const [busy, setBusy] = useState(false)
  const [chat, setChat] = useState([{ text: 'Hi, ask me how to book or cancel transport.' }])

  async function send(e) {
    e.preventDefault()
    const message = text.trim()
    if (!message) return
    setText('')
    setBusy(true)
    setChat(c => [...c, { text: message, mine: true }])
    const reply = await api('/chat', { method: 'POST', body: { message } })
      .then(r => r.reply)
      .catch(() => 'The assistant is unavailable right now.')
    setChat(c => [...c, { text: reply }])
    setBusy(false)
  }

  if (!open) {
    return (
      <button className="chat-toggle" style={place('140px', '40px')} {...handlers}
        onClick={() => { if (!moved.current) setOpen(true); moved.current = false }}>
        Ask assistant
      </button>
    )
  }
  return (
    <section className="chat" style={place('min(320px, 100vw - 40px)', 'min(440px, 100vh - 40px)')}>
      <header {...handlers}><h3>UMT-TMS Assistant</h3><button className="secondary" onClick={() => setOpen(false)}>Close</button></header>
      <div className="messages" aria-live="polite">
        {chat.map((m, i) => <p key={i} className={m.mine ? 'mine' : ''}>{m.text}</p>)}
        {busy && <p>Typing…</p>}
      </div>
      <form onSubmit={send}>
        <input aria-label="Message" maxLength="500" placeholder="Type a message…" value={text} onChange={e => setText(e.target.value)} />
        <button disabled={busy}>Send</button>
      </form>
    </section>
  )
}

export default function Staff({ user, brand, onLogout }) {
  const [page, setPage] = useState('Dashboard')
  const [selected, setSelected] = useState(null)
  const [bookings, setBookings] = useState([])
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  function load() {
    api('/bookings')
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

  function view(id) {
    setPage('My Bookings')
    setMessage('')
    setSelected(id)
    load()
  }

  const booking = bookings.find(b => b.bookingID === selected)
  const month = new Date().toLocaleDateString('en-CA').slice(0, 7)
  const thisMonth = bookings.filter(b => b.eventDate.slice(0, 7) <= month && b.endDate.slice(0, 7) >= month)
  const count = label => thisMonth.filter(b => statusOf(b)[1] === label).length
  const titles = { Dashboard: `Welcome, ${user.name}`, 'New Booking': 'New booking', 'My Bookings': 'My bookings' }

  return (
    <div className="shell">
      <aside className="sidebar">
        {brand}
        <h2>Workspace</h2>
        <nav>
          {Object.keys(titles).map(item => (
            <button key={item} className={page === item ? 'active' : ''} onClick={() => go(item)}><NavIcon name={item} />{item}</button>
          ))}
        </nav>
        <footer>Universiti Malaysia Terengganu</footer>
      </aside>
      <div className="main">
        <TopBar title={booking ? 'Booking Details' : page} user={user} role="Registered UMT Staff" onLogout={onLogout}
          onOpen={id => (id ? view(id) : go('My Bookings'))} />
        <main className="content">
          {error && <p className="error" role="alert">{error}</p>}
          {booking ? (
            <Details key={booking.bookingID} booking={booking} onChanged={load} onBack={() => go('My Bookings')} />
          ) : (
            <>
              <div className="page-head">
                <p className="eyebrow">Registered UMT Staff</p>
                <h2>{titles[page]}</h2>
              </div>
              {message && <p className="success" role="status">{message}</p>}
              {page === 'New Booking' && (
                <NewBooking onCancel={() => go('Dashboard')}
                  onSaved={() => { go('My Bookings'); setMessage('Booking submitted to Pusat Tanggungjawab.') }} />
              )}
              {page === 'Dashboard' && (
                <div className="stats">
                  <div className="card highlight">Total bookings<strong>{thisMonth.length}</strong></div>
                  {['Pending', 'Approved', 'Assigned'].map(s => <div className="card" key={s}>{s}<strong>{count(s)}</strong></div>)}
                </div>
              )}
              {page !== 'New Booking' && (
                <BookingTable title={page === 'Dashboard' ? 'Bookings in the next 7 days' : 'All bookings'}
                  bookings={page === 'Dashboard' ? bookings.filter(inNext7Days) : bookings} onView={view} />
              )}
            </>
          )}
        </main>
      </div>
      <Chatbot />
    </div>
  )
}
