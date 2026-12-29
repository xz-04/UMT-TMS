import { useEffect, useState } from 'react'
import { api, tripPeriod, dateTime } from './api'

const field = (label, value, className) => (
  <div className={className}><dt>{label}</dt><dd>{value}</dd></div>
)

export function TripDetails({ booking: b, badge, message, onAllocate, onBack }) {
  const list = text => (b.allocations.length ? b.allocations.map((a, i) => <div key={i}>{text(a)}</div>) : 'Not assigned yet')
  return (
    <>
      <div className="page-head split">
        <div>
          <p className="eyebrow">Trip assignment / {b.tripID}</p>
          <h2>Trip details</h2>
        </div>
        {badge}
      </div>
      {message && <p className="success" role="status">{message}</p>}
      <section className="card trip-card">
        <h3>Event and trip details</h3>
        <dl className="details">
          {field('Event name', b.eventName, 'wide')}
          {field('Event description', b.eventDetails, 'wide')}
          {field('Trip date', `${dateTime(`${b.eventDate}T${b.startTime}`)} - ${dateTime(`${b.endDate}T${b.endTime}`)}`, 'divide')}
          {field('Expected participants', b.expectedParticipants, 'divide')}
          {field('Destination', b.destination)}
          {field('Pickup location', b.pickupLocation)}
          {field('Requested by', b.applicant, 'divide')}
          {field('Requesting unit', b.department, 'divide')}
          {field('Assigned driver', list(a => `${a.driverName} · ${a.driverID}`), 'divide')}
          {field('Assigned vehicle', list(a => `${a.plateNo} · ${a.vehicleType}`), 'divide')}
          {field('Actual participants', b.actualParticipants ?? 'Not submitted yet', 'divide')}
          {field('Submitted on', b.participantsSubmittedAt ? dateTime(b.participantsSubmittedAt) : '–', 'divide')}
        </dl>
      </section>
      <div className="trip-actions">
        <button className="secondary" onClick={onBack}>Back to trips</button>
        {b.tripStatus === 'AWAITING_ASSIGNMENT' && <button onClick={onAllocate}>Assign trip</button>}
        {b.tripStatus === 'ASSIGNED' && <button onClick={onAllocate}>Adjust allocation</button>}
      </div>
    </>
  )
}

export function Allocation({ booking: b, onBack, onSaved }) {
  const adjusting = b.tripStatus === 'ASSIGNED'
  const [data, setData] = useState(null)
  const [pairs, setPairs] = useState([{ plateNo: '', driverID: '' }])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    api(`/assignments/${b.tripID}`)
      .then(d => {
        setData(d)
        if (d.current.length) setPairs(d.current)
      })
      .catch(err => setError(err.message))
  }, [b.tripID])

  const people = b.actualParticipants ?? b.expectedParticipants
  const vehicles = data?.vehicles ?? []
  const drivers = data?.drivers ?? []
  const seats = pairs.reduce((sum, p) => sum + (vehicles.find(v => v.id === p.plateNo)?.capacity ?? 0), 0)
  const complete = pairs.every(p => p.plateNo && p.driverID)
  // Adjusting needs at least one free vehicle or driver that is not already on this trip
  const noAlternative = adjusting && data &&
    !vehicles.some(v => v.available && !data.current.some(c => c.plateNo === v.id)) &&
    !drivers.some(d => d.available && !data.current.some(c => c.driverID === d.id))

  const update = (index, key, value) => setPairs(pairs.map((p, i) => (i === index ? { ...p, [key]: value } : p)))

  async function save() {
    setBusy(true)
    setError('')
    try {
      await api(`/assignments/${b.tripID}`, { method: 'PUT', body: { pairs } })
      onSaved(adjusting ? 'Allocation updated.' : 'Vehicle and driver assigned.')
    } catch (err) {
      setError(err.message)
      setBusy(false)
    }
  }

  const availability = (title, items) => (
    <section className="card">
      <h3>{title} · {b.eventDate}</h3>
      {items.map(r => (
        <div className="resource" key={r.id}>
          <div>
            <b>{r.label}</b>
            <small>{r.capacity ? `${r.capacity} seats` : ''}{r.capacity && r.reason ? ' · ' : ''}{r.reason}</small>
          </div>
          <span className={`badge ${r.available ? 'APPROVED' : 'REJECTED'}`}>{r.available ? 'Available' : 'Unavailable'}</span>
        </div>
      ))}
      {data && items.length === 0 && <p className="hint">No records found.</p>}
    </section>
  )

  const select = (index, key, label, items) => (
    <label>Pair {index + 1} · {label}
      <select value={pairs[index][key]} onChange={e => update(index, key, e.target.value)}>
        <option value="">Select {label.toLowerCase()}</option>
        {items.map(r => (
          <option key={r.id} value={r.id}
            disabled={!r.available || pairs.some((p, i) => i !== index && p[key] === r.id)}>
            {r.label}{r.capacity ? ` · ${r.capacity} seats` : ''}
          </option>
        ))}
      </select>
    </label>
  )

  return (
    <>
      <div className="page-head split">
        <div>
          <p className="eyebrow">Trip assignment / {b.tripID}</p>
          <h2>{adjusting ? 'Adjust allocation' : 'Assign trip'}</h2>
        </div>
        {adjusting && <span className="badge ASSIGNED">Assigned</span>}
      </div>

      {adjusting && (
        <p className="warning">
          <b>Affected trip: {b.tripID}</b><br />
          This trip already has a confirmed assignment. Saving a change will notify the requester and affected drivers.
        </p>
      )}
      <section className="card block">
        <h3>Trip summary</h3>
        <dl className="summary">
          {field('Event', b.eventName)}
          {field('Trip date', tripPeriod(b))}
          {field('Route', `${b.pickupLocation} → ${b.destination}`)}
          {field('Passengers', people)}
        </dl>
      </section>
      {adjusting && (
        <section className="card block">
          <h3>Current allocation</h3>
          {b.allocations.map((a, i) => <p key={i}>{a.plateNo} · {a.vehicleType} with {a.driverName}</p>)}
        </section>
      )}
      <div className="halves">
        {availability('Vehicles', vehicles)}
        {availability('Drivers', drivers)}
      </div>

      {noAlternative ? (
        <section className="card block">
          <h3>No resources available</h3>
          <p>No replacement vehicle or driver is free for this time. The current allocation is unchanged.</p>
        </section>
      ) : (
        <section className="card block">
          <h3>Vehicle–driver pairs</h3>
          <p className="hint">{seats} seats selected for {people} passengers.</p>
          {pairs.map((p, i) => (
            <div className="pair" key={i}>
              {select(i, 'plateNo', 'Vehicle', vehicles)}
              {select(i, 'driverID', 'Driver', drivers)}
              {pairs.length > 1 && (
                <button className="link" onClick={() => setPairs(pairs.filter((_, n) => n !== i))}>Remove</button>
              )}
            </div>
          ))}
          <button className="secondary" onClick={() => setPairs([...pairs, { plateNo: '', driverID: '' }])}>Add another pair</button>
        </section>
      )}
      {error && <p className="error" role="alert">{error}</p>}
      <div className="trip-actions">
        <button className="secondary" onClick={onBack}>{adjusting ? 'Back' : 'Cancel'}</button>
        <button disabled={busy || noAlternative || !complete || seats < people} onClick={save}>
          {adjusting ? 'Save allocation' : 'Confirm assignment'}
        </button>
      </div>
    </>
  )
}