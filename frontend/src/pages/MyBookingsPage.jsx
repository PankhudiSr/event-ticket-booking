import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client.js';
import Notice from '../components/Notice.jsx';
import { formatDateTime, formatPrice } from '../utils/format.js';

function StatusBadge({ status }) {
  const confirmed = status === 'CONFIRMED';
  return (
    <span
      className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
        confirmed ? 'bg-emerald-500/15 text-emerald-300' : 'bg-slate-500/20 text-slate-300'
      }`}
    >
      {confirmed ? 'Confirmed' : 'Cancelled'}
    </span>
  );
}

/** The logged-in user's bookings, with a Cancel button where cancelling is still allowed. */
export default function MyBookingsPage() {
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [cancellingId, setCancellingId] = useState(null);

  const load = useCallback(async () => {
    try {
      setBookings(await api.myBookings());
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const handleCancel = async (booking) => {
    if (!window.confirm(`Cancel ${booking.tickets} ticket(s) for ${booking.eventName}?`)) return;
    setError('');
    setSuccess('');
    setCancellingId(booking.id);
    try {
      await api.cancelBooking(booking.id);
      setSuccess(`Booking for ${booking.eventName} cancelled. Your tickets were released.`);
    } catch (err) {
      setError(err.message);
    } finally {
      setCancellingId(null);
      load();
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-display text-3xl font-bold sm:text-4xl">My bookings</h1>
        <p className="mt-1 text-slate-400">Everything you have booked, newest first.</p>
      </div>

      <Notice kind="success" onClose={() => setSuccess('')}>
        {success}
      </Notice>
      <Notice kind="error" onClose={() => setError('')}>
        {error}
      </Notice>

      {loading ? (
        <p className="py-16 text-center text-slate-400">Loading your bookings…</p>
      ) : bookings.length === 0 ? (
        <div className="card py-16 text-center">
          <p className="text-lg font-semibold">No bookings yet</p>
          <Link to="/" className="btn-primary mt-4">
            Browse events
          </Link>
        </div>
      ) : (
        <ul className="space-y-4">
          {bookings.map((booking) => (
            <li
              key={booking.id}
              className={`card flex flex-col gap-4 p-5 sm:flex-row sm:items-center sm:justify-between ${
                booking.status === 'CANCELLED' ? 'opacity-70' : ''
              }`}
            >
              <div className="space-y-1.5">
                <div className="flex flex-wrap items-center gap-2">
                  <h2 className="font-display text-lg font-bold">{booking.eventName}</h2>
                  <StatusBadge status={booking.status} />
                </div>
                <p className="text-sm text-slate-400">
                  {booking.venue} &middot; {formatDateTime(booking.startsAt)}
                </p>
                <p className="text-sm text-slate-400">
                  {booking.tickets} ticket{booking.tickets === 1 ? '' : 's'} &middot;{' '}
                  <span className="font-semibold text-slate-200">{formatPrice(booking.totalPrice)}</span> &middot;
                  booked {formatDateTime(booking.bookedAt)}
                </p>
              </div>
              {booking.cancellable && (
                <button
                  type="button"
                  className="btn-danger shrink-0"
                  disabled={cancellingId === booking.id}
                  onClick={() => handleCancel(booking)}
                >
                  {cancellingId === booking.id ? 'Cancelling…' : 'Cancel'}
                </button>
              )}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
