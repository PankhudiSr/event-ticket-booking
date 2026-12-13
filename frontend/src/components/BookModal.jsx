import { useState } from 'react';
import { api } from '../api/client.js';
import { formatDateTime, formatPrice } from '../utils/format.js';
import Modal from './Modal.jsx';
import Notice from './Notice.jsx';

/** Lets the user choose how many tickets to book (1 .. seats available) and shows the total. */
export default function BookModal({ event, onClose, onBooked }) {
  const [tickets, setTickets] = useState(1);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const max = event.seatsAvailable;
  const valid = Number.isInteger(tickets) && tickets >= 1 && tickets <= max;
  const total = valid ? Number(event.price) * tickets : 0;

  const clamp = (value) => Math.min(Math.max(value, 1), max);

  const handleSubmit = async (submitEvent) => {
    submitEvent.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const booking = await api.book(event.id, tickets);
      onBooked(booking);
    } catch (err) {
      setError(err.message);
      setSubmitting(false);
    }
  };

  return (
    <Modal title={`Book: ${event.name}`} onClose={onClose}>
      <form onSubmit={handleSubmit} className="space-y-5">
        <p className="text-sm text-slate-400">
          {event.venue} &middot; {formatDateTime(event.startsAt)}
        </p>
        <Notice kind="error">{error}</Notice>

        <div>
          <label htmlFor="tickets" className="label">
            Number of tickets (max {max})
          </label>
          <div className="flex items-center gap-2">
            <button
              type="button"
              className="btn-ghost !px-3.5"
              aria-label="Fewer tickets"
              onClick={() => setTickets(clamp((valid ? tickets : 1) - 1))}
            >
              −
            </button>
            <input
              id="tickets"
              type="number"
              min={1}
              max={max}
              step={1}
              className="input text-center"
              value={Number.isNaN(tickets) ? '' : tickets}
              onChange={(e) => setTickets(e.target.value === '' ? NaN : Number(e.target.value))}
            />
            <button
              type="button"
              className="btn-ghost !px-3.5"
              aria-label="More tickets"
              onClick={() => setTickets(clamp((valid ? tickets : 0) + 1))}
            >
              +
            </button>
          </div>
          {!valid && (
            <p className="mt-1.5 text-xs text-rose-300">Enter a whole number between 1 and {max}.</p>
          )}
        </div>

        <div className="flex items-center justify-between rounded-xl border border-white/10 bg-white/5 px-4 py-3">
          <span className="text-sm text-slate-400">
            {formatPrice(event.price)} &times; {valid ? tickets : '–'}
          </span>
          <span className="font-display text-2xl font-bold">{formatPrice(total)}</span>
        </div>

        <div className="flex justify-end gap-2">
          <button type="button" className="btn-ghost" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" className="btn-primary" disabled={!valid || submitting}>
            {submitting ? 'Booking…' : 'Confirm booking'}
          </button>
        </div>
      </form>
    </Modal>
  );
}
