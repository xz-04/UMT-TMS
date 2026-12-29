import { useEffect, useState } from 'react'
import { api, tripPeriod, dateTime, inNext7Days } from './api'
import TopBar from './TopBar'
import NavIcon from './NavIcon'
import { rowProps } from './rows'
import { TripDetails, Allocation } from './Trip'
import Vehicles from './Vehicles'
import Schedules from './Schedules'

const TRIP_STATUS = {
  AWAITING_ASSIGNMENT: ['PENDING', 'Awaiting assignment'],
  ASSIGNED: ['ASSIGNED', 'Assigned'],
  ONGOING: ['ASSIGNED', 'Ongoing'],
  COMPLETED: ['APPROVED', 'Completed'],
  CANCELLED: ['CANCELLED', 'Cancelled'],
}

function statusOf(b) {
  if (b.tripStatus === 'CANCELLED') return TRIP_STATUS.CANCELLED
  if (b.status === 'PTJ_APPROVED') return ['PENDING', 'Pending']
  if (b.status === 'REJECTED') return ['REJECTED', 'Rejected']
  return ['APPROVED', 'Approved']
}

const Badge = ({ value: [style, label] }) => <span className={`badge ${style}`}>{label}</span>
const tripDates = b => (b.endDate === b.eventDate ? b.eventDate : `${b.eventDate} to ${b.endDate}`)
const field = (label, value, className) => (
  <div className={className}><dt>{label}</dt><dd>{value}</dd></div>
)

function Table({ title, columns, rows, empty, action }) {
  return (
    <div className="panel">
      <div className="panel-head"><h3>{title}</h3>{action}</div>
      <table>
        <thead><tr>{columns.map(c => <th key={c}>{c}</th>)}</tr></thead>
        <tbody>
          {rows}
          {rows.length === 0 && <tr><td colSpan={columns.length} className="empty">{empty}</td></tr>}
        </tbody>
      </table>
      <footer>Showing {rows.length} records</footer>
    </div>
  )
}

function BookingTable({ title, bookings, onOpen, action }) {
  const [filters, setFilters] = useState({ name: '', date: '', status: '' })
  const set = key => e => setFilters({ ...filters, [key]: e.target.value })
  const shown = bookings.filter(b =>
    b.eventName.toLowerCase().includes(filters.name.trim().toLowerCase()) &&
    (!filters.date || (b.eventDate <= filters.date && b.endDate >= filters.date)) &&
    (!filters.status || statusOf(b)[1] === filters.status))

  return (
    <>
    <div className="filters">
      <label>Event name<input type="search" placeholder="Search event name" value={filters.name} onChange={set('name')} /></label>
      <label>Date<input type="date" value={filters.date} onChange={set('date')} /></label>
      <label>Status
        <select value={filters.status} onChange={set('status')}>
          <option value="">All statuses</option>
          {['Pending', 'Approved', 'Rejected', 'Cancelled'].map(s => <option key={s}>{s}</option>)}
        </select>
      </label>
      <button className="secondary" onClick={() => setFilters({ name: '', date: '', status: '' })}>Clear</button>
    </div>
    <Table title={title} action={action} empty="No bookings to show."
      columns={['Booking ID', 'Event / destination', 'Trip date', 'Status']}
      rows={shown.map(b => (
        <tr key={b.bookingID} {...rowProps(() => onOpen(b.bookingID))}>
          <td><b>{b.bookingID}</b></td>
          <td>{b.eventName} / {b.destination}</td>
          <td>{tripDates(b)}</td>
          <td><Badge value={statusOf(b)} /></td>
        </tr>
      ))} />
    </>
  )
}

const NO_FILTERS = { name: '', date: '', status: '' }

function TripTable({ trips, filters, onFilter, onOpen }) {
  const set = key => e => onFilter({ ...filters, [key]: e.target.value })
  const awaiting = filters.status === 'AWAITING_ASSIGNMENT'
  const shown = trips.filter(b =>
    b.eventName.toLowerCase().includes(filters.name.trim().toLowerCase()) &&
    (!filters.date || (b.eventDate <= filters.date && b.endDate >= filters.date)) &&
    (!filters.status || b.tripStatus === filters.status))

  // Up and down arrows move between rows, Enter opens the trip
  function onKeyDown(e, id) {
    if (e.key === 'Enter') return onOpen(id)
    if (e.key !== 'ArrowUp' && e.key !== 'ArrowDown') return
    e.preventDefault()
    const row = e.currentTarget
    ;(e.key === 'ArrowDown' ? row.nextElementSibling : row.previousElementSibling)?.focus()
  }

  return (
    <>
      <div className="filters">
        <label>Event name<input type="search" placeholder="Search event name" value={filters.name} onChange={set('name')} /></label>
        <label>Date<input type="date" value={filters.date} onChange={set('date')} /></label>
        <label>Status
          <select value={filters.status} onChange={set('status')}>
            <option value="">All statuses</option>
            {Object.entries(TRIP_STATUS).map(([value, [, label]]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </label>
        <button className="secondary" onClick={() => onFilter(NO_FILTERS)}>Clear</button>
      </div>
      <div className="panel">
        <div className="panel-head">
          <h3>{awaiting ? 'Trips awaiting assignment' : 'Trips from approved bookings'}</h3>
          <button onClick={() => onFilter({ ...NO_FILTERS, status: awaiting ? '' : 'AWAITING_ASSIGNMENT' })}>
            {awaiting ? 'View all trips' : 'View awaiting assignment'}
          </button>
        </div>
        <div className="scroll">
          <table>
            <thead>
              <tr><th>Trip ID</th><th>Event / destination</th><th>Trip date</th><th>Expected</th><th>Actual</th><th>Status</th></tr>
            </thead>
            <tbody>
              {shown.map(b => (
                <tr key={b.tripID} className="selectable" tabIndex={0}
                  onClick={() => onOpen(b.bookingID)} onKeyDown={e => onKeyDown(e, b.bookingID)}>
                  <td><b>{b.tripID}</b></td>
                  <td>{b.eventName} / {b.destination}</td>
                  <td>{tripDates(b)}</td>
                  <td>{b.expectedParticipants}</td>
                  <td>{b.actualParticipants ?? '–'}</td>
                  <td><Badge value={TRIP_STATUS[b.tripStatus]} /></td>
                </tr>
              ))}
              {shown.length === 0 && <tr><td colSpan="6" className="empty">No trips match.</td></tr>}
            </tbody>
          </table>
        </div>
        <footer>Showing {shown.length} of {trips.length} trips</footer>
      </div>
    </>
  )
}

function Details({ booking: b, isTrip, onBack, onDone }) {
  const [rejecting, setRejecting] = useState(false)
  const [reason, setReason] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const reviewing = !isTrip && b.status === 'PTJ_APPROVED'

  async function send(approve) {
    setBusy(true)
    setError('')
    try {
      await api(`/bookings/${b.bookingID}/officer-review`, {
        method: 'POST',
        body: { approve, reason: approve ? null : reason },
      })
      onDone(approve
        ? `Booking ${b.bookingID} approved. The trip is now in Trip Assignment.`
        : `Booking ${b.bookingID} rejected.`)
    } catch (err) {
      setError(err.message)
      setBusy(false)
    }
  }

  return (
    <>
      <div className="page-head split">
        <div>
          <p className="eyebrow">{isTrip ? `Trip assignment / ${b.tripID}` : `Bookings / ${b.bookingID}`}</p>
          <h2>{isTrip ? 'Trip details' : reviewing ? 'Review booking' : 'Booking details'}</h2>
        </div>
        <Badge value={isTrip ? TRIP_STATUS[b.tripStatus] : statusOf(b)} />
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
            {isTrip && field('Actual participants', b.actualParticipants ?? 'Not submitted yet', 'divide')}
            {isTrip && field('Submitted on',
              b.participantsSubmittedAt ? dateTime(b.participantsSubmittedAt) : '–', 'divide')}
            {b.status === 'REJECTED' && field('Rejection reason', b.rejectionReason, 'wide divide')}
          </dl>
        </section>
        {reviewing && (
          <aside>
            <section className="card highlight stage">
              <h3>Review stage</h3>
              <dl>
                <dt>Pusat Tanggungjawab</dt><dd>Approved</dd>
                <dt>Transport Office</dt><dd>Awaiting your decision</dd>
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

export default function TransportOfficer({ user, brand, onLogout }) {
  const [page, setPage] = useState('Dashboard')
  const [selected, setSelected] = useState(null)
  const [allocating, setAllocating] = useState(false)
  const [filters, setFilters] = useState(NO_FILTERS)
  const [bookings, setBookings] = useState([])
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  function load() {
    api('/bookings/ptj-approved')
      .then(data => { setBookings([...data].sort((a, b) => a.eventDate.localeCompare(b.eventDate))); setError('') })
      .catch(err => setError(err.message))
  }
  useEffect(load, [])

  function go(next, id = null) {
    setPage(next)
    setSelected(id)
    setAllocating(false)
    setMessage('')
    load()
  }

  // from an affected-trips list: straight to Adjust Allocation
  function openAdjust(id) {
    go('Trip Assignment', id)
    setAllocating(true)
  }

  const booking = bookings.find(b => b.bookingID === selected)
  const trips = bookings.filter(b => b.tripID)
  const soon = bookings.filter(inNext7Days)
  const openBooking = id => go('Bookings', id)
  const nav = ['Dashboard', 'Bookings', 'Vehicles', 'Trip Assignment', 'Driver Schedules', 'Fuel Logs', 'Maintenance']
  const ready = ['Dashboard', 'Bookings', 'Vehicles', 'Trip Assignment', 'Driver Schedules']
  const headings = { Dashboard: `Welcome, ${user.name}`, Bookings: 'View bookings', 'Trip Assignment': 'Trips list' }
  const stats = [
    ['Pending review', bookings.filter(b => b.status === 'PTJ_APPROVED').length],
    ['Approved bookings', soon.filter(b => statusOf(b)[1] === 'Approved').length],
    ['Awaiting assignment', soon.filter(b => b.tripStatus === 'AWAITING_ASSIGNMENT').length],
    ['Assigned trips', soon.filter(b => b.tripStatus === 'ASSIGNED').length],
  ]

  return (
    <div className="shell">
      <aside className="sidebar">
        {brand}
        <h2>Workspace</h2>
        <nav>
          {nav.map(item => (
            <button key={item} className={page === item ? 'active' : ''}
              disabled={!ready.includes(item)} onClick={() => go(item)}>
              <NavIcon name={item} />{item}
            </button>
          ))}
        </nav>
        <footer>Universiti Malaysia Terengganu</footer>
      </aside>
      <div className="main">
        <TopBar title={page} user={user} role="Transport Officer" onLogout={onLogout}
          onOpen={(id, type) => go(['Cancellation', 'Participants', 'Unavailable'].includes(type) ? 'Trip Assignment' : 'Bookings', id)} />
        <main className="content">
          {error && <p className="error" role="alert">{error}</p>}
          {page === 'Vehicles' ? <Vehicles onOpenTrip={openAdjust} />
            : page === 'Driver Schedules' ? <Schedules onOpenTrip={openAdjust} /> : booking && page === 'Trip Assignment' && booking.tripID ? (
            allocating ? (
              <Allocation booking={booking} onBack={() => setAllocating(false)}
                onSaved={text => { go(page, booking.bookingID); setMessage(text) }} />
            ) : (
              <TripDetails booking={booking} badge={<Badge value={TRIP_STATUS[booking.tripStatus]} />}
                message={message} onBack={() => go(page)}
                onAllocate={() => { setMessage(''); setAllocating(true) }} />
            )
          ) : booking ? (
            <Details key={`${page}-${booking.bookingID}`} booking={booking}
              isTrip={false}
              onBack={() => go(page)}
              onDone={text => { go('Bookings'); setMessage(text) }} />
          ) : (
            <>
              <div className="page-head">
                <p className="eyebrow">Transport Officer</p>
                <h2>{headings[page]}</h2>
              </div>
              {message && <p className="success" role="status">{message}</p>}
              {page === 'Dashboard' && (
                <>
                  <div className="stats">
                    {stats.map(([label, value], i) => (
                      <div className={i ? 'card' : 'card highlight'} key={label}>{label}<strong>{value}</strong></div>
                    ))}
                  </div>
                  <BookingTable key="soon" title="Bookings in the next 7 days" bookings={soon} onOpen={openBooking}
                    action={<button className="secondary" onClick={() => go('Bookings')}>Open bookings</button>} />
                </>
              )}
              {page === 'Bookings' && (
                <BookingTable key="all" title="Approved by Pusat Tanggungjawab" bookings={bookings} onOpen={openBooking} />
              )}
              {page === 'Trip Assignment' && (
                <TripTable trips={trips} filters={filters} onFilter={setFilters}
                  onOpen={id => go('Trip Assignment', id)} />
              )}
            </>
          )}
        </main>
      </div>
    </div>
  )
}
