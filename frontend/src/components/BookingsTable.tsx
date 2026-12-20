import { useMemo, useState } from 'react';
import type { BookingDetails } from '../types';

interface BookingsTableProps {
  bookings: BookingDetails[];
  loading: boolean;
  error: string | null;
  onRefresh: () => void;
  onSelectSeat: (booking: BookingDetails) => void;
}

function formatClass(bookingClass: string | null): string {
  if (!bookingClass) return '—';
  return bookingClass
    .toLowerCase()
    .split('_')
    .map((word) => word.charAt(0).toUpperCase() + word.slice(1))
    .join(' ');
}

export function BookingsTable({
  bookings,
  loading,
  error,
  onRefresh,
  onSelectSeat,
}: BookingsTableProps) {
  const [query, setQuery] = useState('');

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return bookings;
    return bookings.filter((b) =>
      [b.bookingNumber, b.firstName, b.lastName, b.from, b.to, b.seatNumber, b.bookingStatus, b.bookingClass]
        .filter(Boolean)
        .some((val) => String(val).toLowerCase().includes(q))
    );
  }, [bookings, query]);

  return (
    <section className="panel bookings-panel">
      <div className="panel-header">
        <div>
          <h2>Flight Bookings</h2>
          <p className="panel-subtitle">
            Persisted in H2 (JPA) · {bookings.length} total booking{bookings.length === 1 ? '' : 's'}
          </p>
        </div>
        <div className="bookings-actions">
          <input
            type="search"
            className="search-input"
            placeholder="Filter bookings…"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
          <button className="btn secondary" onClick={onRefresh} disabled={loading}>
            {loading ? 'Refreshing…' : 'Refresh'}
          </button>
        </div>
      </div>

      {error && <div className="inline-error">{error}</div>}

      <div className="table-wrap">
        <table className="bookings-table">
          <thead>
            <tr>
              <th>Booking #</th>
              <th>Passenger</th>
              <th>Date</th>
              <th>Route</th>
              <th>Seat</th>
              <th>Class</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {filtered.length === 0 ? (
              <tr>
                <td colSpan={7} className="empty-cell">
                  {loading ? 'Loading bookings…' : 'No matching bookings found.'}
                </td>
              </tr>
            ) : (
              filtered.map((b) => (
                <tr key={b.bookingNumber}>
                  <td className="mono strong">#{b.bookingNumber}</td>
                  <td>
                    {b.firstName} {b.lastName}
                  </td>
                  <td className="mono">{b.date ?? '—'}</td>
                  <td>
                    <span className="route-chip">
                      <span>{b.from ?? '—'}</span>
                      <span className="route-arrow">→</span>
                      <span>{b.to ?? '—'}</span>
                    </span>
                  </td>
                  <td>
                    <button
                      type="button"
                      className="seat-chip"
                      onClick={() => onSelectSeat(b)}
                      disabled={b.bookingStatus === 'CANCELLED'}
                      title={
                        b.bookingStatus === 'CANCELLED'
                          ? 'Cancelled booking'
                          : 'Click to change seat'
                      }
                    >
                      {b.seatNumber ?? '—'}
                    </button>
                  </td>
                  <td>
                    <span className="class-text">{formatClass(b.bookingClass)}</span>
                  </td>
                  <td>
                    <span className={`status-pill ${b.bookingStatus?.toLowerCase() ?? ''}`}>
                      {b.bookingStatus ?? '—'}
                    </span>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      <div className="table-footer">
        <span>Tip: Click any seat badge to open the seat selector, or ask the assistant in chat.</span>
        <a href="http://localhost:8081/h2-console" target="_blank" rel="noreferrer">
          Open H2 Console ↗
        </a>
      </div>
    </section>
  );
}
