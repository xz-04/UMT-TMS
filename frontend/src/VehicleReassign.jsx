import { dateTime } from './api'

const period = job => `${dateTime(job.start)} - ${dateTime(job.end)}`

export function AffectedTrips({ vehicle, onOpenTrip }) {
  return (
    <>
      <p className="warning">
        <b>{vehicle.plateNo} is {vehicle.status === 'UNAVAILABLE' ? 'unavailable' : 'under maintenance'}.</b><br />
        {vehicle.affected.length ? `${vehicle.affected.length} trip(s) need a replacement vehicle.` : 'No trip is affected.'}
      </p>
      {vehicle.affected.map(job => (
        <section className="card block job" key={job.tripID}>
          <div><b>{job.eventName}</b><small className="muted">{job.tripID} · {period(job)}</small></div>
          <button className="secondary" onClick={() => onOpenTrip(job.bookingID)}>Adjust allocation</button>
        </section>
      ))}
    </>
  )
}
