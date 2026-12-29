import { useEffect, useState } from 'react'
import { api, dateTime } from './api'
import './schedules.css'
import { rowProps } from './rows'

const iso = date => date.toLocaleDateString('en-CA')
const addDays = (date, n) => new Date(date.getFullYear(), date.getMonth(), date.getDate() + n)
const sunday = date => addDays(date, -date.getDay())
const period = job => `${dateTime(job.start)} - ${dateTime(job.end)}`

const leaveOn = (driver, day) => driver.leaves.find(l => l.startDate <= day && l.endDate >= day)

function DayItems({ driver, day, onPick, onEditLeave }) {
  const away = leaveOn(driver, day)
  return (
    <>
      {away && (
        <button className="chip away" title="Edit unavailable dates"
          onClick={e => { e.stopPropagation(); onEditLeave(driver, away) }}>
          Unavailable ✎
        </button>
      )}
      {driver.trips.filter(t => t.start.slice(0, 10) <= day && t.end.slice(0, 10) >= day).map(t => (
        <button className={`chip ${away ? 'away' : ''}`} key={t.tripID} title="Reassign driver"
          onClick={e => { e.stopPropagation(); onPick(driver, t) }}>
          {t.eventName}<small>{t.start.slice(11, 16)}–{t.end.slice(11, 16)}</small>
        </button>
      ))}
    </>
  )
}

function Stepper({ label, unit, onStep }) {
  return (
    <div className="week-nav">
      <button className="secondary" aria-label={`Previous ${unit}`} onClick={() => onStep(-1)}>‹</button>
      <b>{label}</b>
      <button className="secondary" aria-label={`Next ${unit}`} onClick={() => onStep(1)}>›</button>
    </div>
  )
}

function Month({ driver, month, onMonth, onPick, onEditLeave, onBack }) {
  const length = new Date(month.getFullYear(), month.getMonth() + 1, 0).getDate()
  const days = Array.from({ length }, (_, i) => addDays(month, i))
  return (
    <>
      <div className="page-head">
        <p className="eyebrow">Driver schedules / {driver.driverID}</p>
        <h2>{driver.name}’s monthly schedule</h2>
      </div>
      <div className="panel">
        <Stepper unit="month" label={month.toLocaleDateString('en-MY', { month: 'long', year: 'numeric' })}
          onStep={n => onMonth(new Date(month.getFullYear(), month.getMonth() + n, 1))} />
        <div className="calendar">
          <div className="month">
            {['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'].map(d => <b key={d}>{d}</b>)}
            {Array.from({ length: month.getDay() }, (_, i) => <div key={`blank-${i}`} />)}
            {days.map(d => (
              <div key={iso(d)}>
                <span>{d.getDate()}</span>
                <DayItems driver={driver} day={iso(d)} onPick={onPick} onEditLeave={onEditLeave} />
              </div>
            ))}
          </div>
        </div>
      </div>
      <button className="secondary" onClick={onBack}>Back to driver calendar</button>
    </>
  )
}

function Calendar({ drivers, week, onWeek, onPick, onDriver, onEditLeave }) {
  const days = Array.from({ length: 7 }, (_, i) => addDays(week, i))
  return (
    <div className="panel">
      <Stepper unit="week" onStep={n => onWeek(addDays(week, n * 7))}
        label={`${days[0].toLocaleDateString('en-MY')} - ${days[6].toLocaleDateString('en-MY')}`} />
      <div className="calendar">
        <table>
          <thead>
            <tr>
              <th>Driver</th>
              {days.map(d => <th key={iso(d)}>{d.toLocaleDateString('en-MY', { weekday: 'short', day: 'numeric' })}</th>)}
            </tr>
          </thead>
          <tbody>
            {drivers.map(driver => (
              <tr key={driver.driverID} {...rowProps(() => onDriver(driver.driverID))}>
                <td><b>{driver.name}</b><small className="muted">{driver.driverID}</small></td>
                {days.map(d => <td key={iso(d)}><DayItems driver={driver} day={iso(d)} onPick={onPick} onEditLeave={onEditLeave} /></td>)}
              </tr>
            ))}
            {drivers.length === 0 && <tr><td colSpan="8" className="empty">No drivers found.</td></tr>}
          </tbody>
        </table>
      </div>
      <footer>Showing {drivers.length} drivers</footer>
    </div>
  )
}

function Reassign({ driver, job, onBack, onSaved }) {
  const [data, setData] = useState(null)
  const [choice, setChoice] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    api(`/assignments/${job.tripID}`).then(setData).catch(err => setError(err.message))
  }, [job.tripID])

  const free = data?.drivers.filter(d => d.available && !data.current.some(p => p.driverID === d.id)) ?? []

  async function save() {
    setBusy(true)
    setError('')
    const pairs = data.current.map(p => (p.driverID === driver.driverID ? { ...p, driverID: choice } : p))
    try {
      await api(`/assignments/${job.tripID}`, { method: 'PUT', body: { pairs } })
      onSaved()
    } catch (err) {
      setError(err.message)
      setBusy(false)
    }
  }

  return (
    <>
      <div className="page-head">
        <p className="eyebrow">Driver schedules / Reassign</p>
        <h2>Reassign driver</h2>
      </div>
      <section className="card block">
        <h3>Trip summary</h3>
        <p><b>{job.eventName}</b></p>
        <p>{job.tripID} · {period(job)}</p>
        <p>{job.route}</p>
        <p>Current driver: <b>{driver.name} · {driver.driverID}</b></p>
      </section>
      <section className="card block">
        <h3>Available drivers</h3>
        {free.map(d => (
          <label className="choice" key={d.id}>
            <input type="radio" name="driver" checked={choice === d.id} onChange={() => setChoice(d.id)} />
            {d.label}
          </label>
        ))}
        {data && free.length === 0 && (
          <p className="empty"><b>No driver available</b><br />No replacement driver is free for this trip.</p>
        )}
      </section>
      {error && <p className="error" role="alert">{error}</p>}
      <div className="trip-actions">
        <button className="secondary" onClick={onBack}>Back</button>
        <button disabled={busy || !choice} onClick={save}>Save reassignment</button>
      </div>
    </>
  )
}

function LeaveDialog({ drivers, editing, onClose, onSaved }) {
  const [start, setStart] = useState(editing?.leave.startDate ?? '')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function submit(e) {
    e.preventDefault()
    const data = Object.fromEntries(new FormData(e.target))
    const driverID = editing ? editing.driver.driverID : data.driverID
    const body = { startDate: data.startDate, endDate: data.endDate }
    setBusy(true)
    try {
      const affected = editing
        ? await api(`/drivers/leave/${editing.leave.leaveID}`, { method: 'PUT', body })
        : await api(`/drivers/${driverID}/leave`, { method: 'POST', body })
      onSaved(drivers.find(d => d.driverID === driverID), affected, body)
    } catch (err) {
      setError(err.message)
      setBusy(false)
    }
  }

  return (
    <div className="overlay">
      <form className="modal" role="dialog" aria-modal="true" aria-labelledby="leave-title" onSubmit={submit}>
        <h3 id="leave-title">{editing ? 'Edit unavailable dates' : 'Mark unavailable'}</h3>
        <label>Driver *
          <select name="driverID" required disabled={Boolean(editing)} defaultValue={editing?.driver.driverID ?? ''}>
            <option value="" disabled>Select driver</option>
            {drivers.map(d => <option key={d.driverID} value={d.driverID}>{d.name} · {d.driverID}</option>)}
          </select>
        </label>
        <label>Start date *<input type="date" name="startDate" required defaultValue={editing?.leave.startDate} onChange={e => setStart(e.target.value)} /></label>
        <label>End date *<input type="date" name="endDate" required min={start} defaultValue={editing?.leave.endDate} /></label>
        {error && <p className="error" role="alert">{error}</p>}
        <div className="actions">
          <button type="button" className="secondary" onClick={onClose}>Cancel</button>
          <button disabled={busy}>Save unavailability</button>
        </div>
      </form>
    </div>
  )
}

export default function Schedules({ onOpenTrip }) {
  const [drivers, setDrivers] = useState([])
  const [week, setWeek] = useState(() => sunday(new Date()))
  const [driverID, setDriverID] = useState(null)
  const [month, setMonth] = useState(null)
  const [marking, setMarking] = useState(false)
  const [affected, setAffected] = useState(null) // { driver, jobs, leave }
  const [reassign, setReassign] = useState(null) // { driver, job }
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  function load() {
    api('/drivers').then(setDrivers).catch(err => setError(err.message))
  }
  useEffect(load, [])

  function saved() {
    setMessage('Driver reassigned.')
    setReassign(null)
    load()
  }

  if (reassign) {
    return <Reassign {...reassign} onBack={() => setReassign(null)} onSaved={saved} />
  }

  if (affected) {
    return (
      <>
        <div className="page-head">
          <p className="eyebrow">Driver schedules / Unavailability</p>
          <h2>Affected trips</h2>
        </div>
        {message && <p className="success" role="status">{message}</p>}
        <p className="warning">
          <b>{affected.driver.name} is unavailable from {affected.leave.startDate} to {affected.leave.endDate}.</b><br />
          {affected.jobs.length ? `${affected.jobs.length} trip(s) need a replacement driver.` : 'No trip is affected.'}
        </p>
        {affected.jobs.map(job => (
          <section className="card block job" key={job.tripID}>
            <div><b>{job.eventName}</b><small className="muted">{job.tripID} · {period(job)}</small></div>
            <button className="secondary" onClick={() => onOpenTrip(job.bookingID)}>Adjust allocation</button>
          </section>
        ))}
        <button className="secondary" onClick={() => { setAffected(null); setMessage('') }}>Back to calendar</button>
      </>
    )
  }

  const pick = (driver, job) => { setMessage(''); setReassign({ driver, job }) }
  const selected = drivers.find(d => d.driverID === driverID)
  const editLeave = (driver, leave) => { setMessage(''); setMarking({ driver, leave }) }
  // marking is true for a new record, or { driver, leave } when editing one
  const dialog = marking && (
    <LeaveDialog drivers={drivers} editing={marking === true ? null : marking} onClose={() => setMarking(false)}
      onSaved={(driver, jobs, leave) => {
        setMarking(false)
        setAffected({ driver, jobs, leave })
        load()
      }} />
  )

  if (selected) {
    return (
      <>
        {message && <p className="success" role="status">{message}</p>}
        <Month driver={selected} month={month} onMonth={setMonth} onPick={pick} onEditLeave={editLeave}
          onBack={() => { setDriverID(null); setMessage('') }} />
        {dialog}
      </>
    )
  }

  return (
    <>
      <div className="page-head split">
        <div>
          <p className="eyebrow">Transport Officer</p>
          <h2>Driver calendar</h2>
        </div>
        <button onClick={() => { setMessage(''); setMarking(true) }}>Mark unavailable</button>
      </div>
      {message && <p className="success" role="status">{message}</p>}
      {error && <p className="error" role="alert">{error}</p>}
      <Calendar drivers={drivers} week={week} onWeek={setWeek}
        onPick={pick} onEditLeave={editLeave} onDriver={id => {
          // open on the month shown in the weekly view
          const middle = addDays(week, 3)
          setMonth(new Date(middle.getFullYear(), middle.getMonth(), 1))
          setMessage('')
          setDriverID(id)
        }} />
      {dialog}
    </>
  )
}
