import { useEffect, useState } from 'react'
import { api } from './api'
import './vehicles.css'
import { rowProps } from './rows'
import { AffectedTrips } from './VehicleReassign'

const TYPES = ['Bus', 'Minibus', 'Van', 'Car']

function statusOf(v) {
  if (v.status === 'UNDER_MAINTENANCE') return ['PENDING', 'Under maintenance']
  if (v.status === 'UNAVAILABLE') return ['REJECTED', 'Unavailable']
  if (v.onTrip) return ['ASSIGNED', 'On a trip']
  return ['APPROVED', 'Available']
}

function VehicleForm({ vehicle, onCancel, onSaved }) {
  const editing = Boolean(vehicle)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(e) {
    e.preventDefault()
    const body = Object.fromEntries(new FormData(e.target))
    body.capacity = Number(body.capacity)
    setBusy(true)
    try {
      await api(editing ? `/vehicles/${encodeURIComponent(vehicle.plateNo)}` : '/vehicles',
        { method: editing ? 'PUT' : 'POST', body })
      onSaved(editing ? 'Vehicle updated.' : 'Vehicle added.',
        editing && body.status !== 'AVAILABLE' && vehicle.status === 'AVAILABLE' ? vehicle.plateNo : null)
    } catch (err) {
      setError(err.message)
      setBusy(false)
    }
  }

  return (
    <>
      <div className="page-head">
        <p className="eyebrow">Fleet / Vehicles</p>
        <h2>{editing ? 'Edit vehicle' : 'Add vehicle'}</h2>
      </div>
      <form className="card vehicle-form" onSubmit={submit}>
        <h3>Vehicle details</h3>
        <p className="hint">Fields marked * are required.</p>
        <label>Plate number *
          <input name="plateNo" required maxLength="10" placeholder="e.g. TCU2147"
            defaultValue={vehicle?.plateNo} readOnly={editing} />
        </label>
        <label>Description *
          <input name="description" required maxLength="255" placeholder="e.g. year, make, model and colour"
            defaultValue={vehicle?.description ?? ''} />
        </label>
        <div className="row">
          <label>Vehicle type *
            <select name="type" required defaultValue={vehicle?.type ?? ''}>
              <option value="" disabled>Select vehicle type</option>
              {TYPES.map(t => <option key={t}>{t}</option>)}
            </select>
          </label>
          <label>Capacity *
            <input name="capacity" type="number" min="1" max="99" required
              placeholder="Excluding the driver" defaultValue={vehicle?.capacity} />
          </label>
        </div>
        <label>Status *
          <select name="status" defaultValue={vehicle?.status ?? 'AVAILABLE'}>
            <option value="AVAILABLE">Available</option>
            <option value="UNDER_MAINTENANCE">Under maintenance</option>
            <option value="UNAVAILABLE">Unavailable</option>
          </select>
        </label>
        {error && <p className="error" role="alert">{error}</p>}
        <div className="actions">
          <button type="button" className="secondary" onClick={onCancel}>Cancel</button>
          <button disabled={busy}>{editing ? 'Save changes' : 'Add vehicle'}</button>
        </div>
      </form>
    </>
  )
}

export default function Vehicles({ onOpenTrip }) {
  const [vehicles, setVehicles] = useState([])
  const [viewing, setViewing] = useState(null) // plate number
  const [affected, setAffected] = useState(null) // plate number
  const [editing, setEditing] = useState(null) // null = list, 'new', or a vehicle
  const [deleting, setDeleting] = useState(null)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  function load() {
    return api('/vehicles').then(setVehicles).catch(err => setError(err.message))
  }
  useEffect(() => { load() }, [])

  function open(value) {
    setMessage('')
    setError('')
    setEditing(value)
  }

  async function remove() {
    try {
      await api(`/vehicles/${encodeURIComponent(deleting.plateNo)}`, { method: 'DELETE' })
      setMessage('Vehicle deleted.')
      setViewing(null)
      load()
    } catch (err) {
      setError(err.message)
    }
    setDeleting(null)
  }

  if (editing) {
    return (
      <VehicleForm vehicle={editing === 'new' ? null : editing} onCancel={() => open(null)}
        onSaved={async (text, unavailable) => {
          await load() // fetch the affected trips before showing them
          open(null)
          setMessage(text)
          setAffected(unavailable)
        }} />
    )
  }

  const unavailable = vehicles.find(v => v.plateNo === affected)
  if (unavailable) {
    return (
      <>
        <div className="page-head">
          <p className="eyebrow">Fleet / Unavailability</p>
          <h2>Affected trips</h2>
        </div>
        {message && <p className="success" role="status">{message}</p>}
        <AffectedTrips vehicle={unavailable} onOpenTrip={onOpenTrip} />
        <button className="secondary" onClick={() => { setAffected(null); setMessage('') }}>Back</button>
      </>
    )
  }

  const vehicle = vehicles.find(v => v.plateNo === viewing)
  const field = (label, value, className) => (
    <div className={className}><dt>{label}</dt><dd>{value}</dd></div>
  )

  const dialog = deleting && (
    <div className="overlay">
      <div className="modal" role="dialog" aria-modal="true" aria-labelledby="delete-title">
        <h3 id="delete-title">Delete vehicle?</h3>
        <p>Remove {deleting.plateNo} ({deleting.type}) from the fleet? This cannot be undone.</p>
        <div className="actions">
          <button className="secondary" onClick={() => setDeleting(null)}>Cancel</button>
          <button className="danger" onClick={remove}>Delete vehicle</button>
        </div>
      </div>
    </div>
  )

  if (vehicle) {
    const [style, label] = statusOf(vehicle)
    return (
      <>
        <div className="page-head split">
          <div>
            <p className="eyebrow">Fleet / {vehicle.plateNo}</p>
            <h2>Vehicle details</h2>
          </div>
          <span className={`badge ${style}`}>{label}</span>
        </div>
        {message && <p className="success" role="status">{message}</p>}
        {error && <p className="error" role="alert">{error}</p>}
        <section className="card">
          <dl className="details">
            {field('Plate number', vehicle.plateNo)}
            {field('Vehicle type', vehicle.type)}
            {field('Capacity', `${vehicle.capacity} seats`, 'divide')}
            {field('Status', label, 'divide')}
            {field('Description', vehicle.description || '–', 'wide divide')}
          </dl>
        </section>
        {vehicle.status !== 'AVAILABLE' && (
          <div className="affected">
            <AffectedTrips vehicle={vehicle} onOpenTrip={onOpenTrip} />
          </div>
        )}
        <div className="trip-actions">
          <button className="secondary" onClick={() => { setViewing(null); setMessage(''); setError('') }}>Back to list</button>
          <button className="danger" onClick={() => { setMessage(''); setError(''); setDeleting(vehicle) }}>Delete</button>
          <button onClick={() => open(vehicle)}>Edit</button>
        </div>
        {dialog}
      </>
    )
  }

  return (
    <>
      <div className="page-head split">
        <div>
          <p className="eyebrow">Fleet</p>
          <h2>Vehicle list</h2>
        </div>
        <button onClick={() => open('new')}>Add vehicle</button>
      </div>
      {message && <p className="success" role="status">{message}</p>}
      {error && <p className="error" role="alert">{error}</p>}
      <div className="panel">
        <table className="vehicle-table">
          <thead>
            <tr><th>Plate number</th><th>Vehicle type</th><th>Description</th><th>Capacity</th><th>Status</th></tr>
          </thead>
          <tbody>
            {vehicles.map(v => {
              const [style, label] = statusOf(v)
              return (
                <tr key={v.plateNo} {...rowProps(() => { setMessage(''); setError(''); setViewing(v.plateNo) })}>
                  <td><b>{v.plateNo}</b></td>
                  <td>{v.type}</td>
                  <td>{v.description || '–'}</td>
                  <td>{v.capacity} seats</td>
                  <td><span className={`badge ${style}`}>{label}</span></td>
                </tr>
              )
            })}
            {vehicles.length === 0 && <tr><td colSpan="5" className="empty">No vehicles yet.</td></tr>}
          </tbody>
        </table>
        <footer>Showing {vehicles.length} vehicles</footer>
      </div>

    </>
  )
}
