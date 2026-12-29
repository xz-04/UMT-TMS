import './layout.css'

const PATHS = {
  Dashboard: 'M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z',
  'New Booking': 'M12 5v14M5 12h14',
  'My Bookings': 'M6 3h12v18H6zM9 8h6M9 12h6M9 16h4',
  'Booking Review': 'M5 13l4 4L19 7',
  Booking: 'M6 3h12v18H6zM9 8h6M9 12h6M9 16h4',
  Bookings: 'M6 3h12v18H6zM9 8h6M9 12h6M9 16h4',
  Vehicles: 'M5 4h14v13H5zM5 11h14M8 14h.01M16 14h.01M7 17v3M17 17v3',
  'Trip Assignment': 'M5 13l4 4L19 7',
  'Driver Schedules': 'M4 5h16v15H4zM4 10h16M8 3v4M16 3v4',
  'Fuel Logs': 'M5 21V4h9v17M3 21h13M7 8h5M14 10h3v7a1.5 1.5 0 0 0 3 0V9l-3-3',
  Maintenance: 'M14.5 6.5a4 4 0 0 0-5.3 5.2L3.5 17.5l3 3 5.8-5.7a4 4 0 0 0 5.2-5.3L15 12l-3-3z',
}

export default function NavIcon({ name }) {
  return (
    <svg className="nav-icon" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor"
      strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d={PATHS[name]} />
    </svg>
  )
}
