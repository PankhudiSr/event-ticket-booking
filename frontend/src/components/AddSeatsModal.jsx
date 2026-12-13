import { useState } from 'react';
import { api } from '../api/client.js';
import Modal from './Modal.jsx';
import Notice from './Notice.jsx';

/** Admin dialog to add capacity to an event. */
export default function AddSeatsModal({ event, onClose, onSaved }) {
  const [seats, setSeats] = useState(10);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const valid = Number.isInteger(seats) && seats >= 1;

  const handleSubmit = async (submitEvent) => {
    submitEvent.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      onSaved(await api.addSeats(event.id, seats));
    } catch (err) {
      setError(err.message);
      setSubmitting(false);
    }
  };

  return (
    <Modal title={`Add seats: ${event.name}`} onClose={onClose}>
      <form onSubmit={handleSubmit} className="space-y-4">
        <Notice kind="error">{error}</Notice>
        <p className="text-sm text-slate-400">Currently {event.seatsAvailable} seat(s) available.</p>
        <div>
          <label htmlFor="add-seats" className="label">
            Seats to add
          </label>
          <input
            id="add-seats"
            type="number"
            min={1}
            step={1}
            className="input"
            value={Number.isNaN(seats) ? '' : seats}
            onChange={(e) => setSeats(e.target.value === '' ? NaN : Number(e.target.value))}
          />
        </div>
        <div className="flex justify-end gap-2">
          <button type="button" className="btn-ghost" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" className="btn-primary" disabled={!valid || submitting}>
            {submitting ? 'Adding…' : 'Add seats'}
          </button>
        </div>
      </form>
    </Modal>
  );
}
