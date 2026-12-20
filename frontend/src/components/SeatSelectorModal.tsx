import { useState } from 'react';
import type { BookingDetails } from '../types';

const ROWS = 12;
const SEAT_LETTERS = ['A', 'B', 'C', 'D', 'E', 'F'];

interface SeatSelectorModalProps {
  booking: BookingDetails;
  onConfirm: (seatNumber: string) => Promise<void>;
  onClose: () => void;
}

export function SeatSelectorModal({ booking, onConfirm, onClose }: SeatSelectorModalProps) {
  const [selectedSeat, setSelectedSeat] = useState<string>(booking.seatNumber ?? '1A');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSave = async () => {
    setSaving(true);
    setError(null);
    try {
      await onConfirm(selectedSeat);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update seat');
      setSaving(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose} role="dialog" aria-modal="true">
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <div>
            <h3>Select a Seat</h3>
            <p className="modal-subtitle">
              Booking #{booking.bookingNumber} · {booking.firstName} {booking.lastName}
              {booking.from && booking.to ? ` · ${booking.from} → ${booking.to}` : ''}
            </p>
          </div>
          <button className="icon-btn" onClick={onClose} aria-label="Close modal">
            ✕
          </button>
        </div>

        <div className="seat-legend">
          <span><i className="legend-dot available" /> Available</span>
          <span><i className="legend-dot current" /> Current ({booking.seatNumber})</span>
          <span><i className="legend-dot selected" /> Selected ({selectedSeat})</span>
        </div>

        <div className="cabin">
          <div className="cabin-header">
            <span className="row-num" />
            {SEAT_LETTERS.map((letter) => (
              <span key={letter} className={`col-label ${letter === 'C' ? 'aisle-after' : ''}`}>
                {letter}
              </span>
            ))}
          </div>
          {Array.from({ length: ROWS }, (_, idx) => idx + 1).map((row) => (
            <div key={row} className="seat-row">
              <span className="row-num">{row}</span>
              {SEAT_LETTERS.map((letter) => {
                const seatId = `${row}${letter}`;
                const isSelected = selectedSeat === seatId;
                const isCurrent = booking.seatNumber === seatId;
                const cls = [
                  'seat-btn',
                  isSelected ? 'selected' : isCurrent ? 'current' : 'available',
                  letter === 'C' ? 'aisle-after' : '',
                ].join(' ');
                return (
                  <button
                    key={seatId}
                    type="button"
                    className={cls}
                    onClick={() => setSelectedSeat(seatId)}
                    title={`Seat ${seatId}`}
                  >
                    {letter}
                  </button>
                );
              })}
            </div>
          ))}
        </div>

        {error && <div className="inline-error">{error}</div>}

        <div className="modal-footer">
          <button className="btn secondary" onClick={onClose} disabled={saving}>
            Cancel
          </button>
          <button className="btn primary" onClick={handleSave} disabled={saving}>
            {saving ? 'Saving…' : `Confirm Seat ${selectedSeat}`}
          </button>
        </div>
      </div>
    </div>
  );
}
