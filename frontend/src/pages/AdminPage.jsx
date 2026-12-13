import { useCallback, useEffect, useState } from 'react';
import { api } from '../api/client.js';
import AddSeatsModal from '../components/AddSeatsModal.jsx';
import EventFormModal from '../components/EventFormModal.jsx';
import Notice from '../components/Notice.jsx';
import { formatDateTime, formatPrice } from '../utils/format.js';

/** Admin console: add, edit and delete events, and add seats. */
export default function AdminPage() {
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  // modal: null | { type: 'form', event? } | { type: 'seats', event }
  const [modal, setModal] = useState(null);

  const load = useCallback(async () => {
    try {
      setEvents(await api.listEvents());
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const handleSaved = (saved, wasEdit) => {
    setModal(null);
    setSuccess(`Event “${saved.name}” ${wasEdit ? 'updated' : 'created'}.`);
    load();
  };

  const handleSeatsAdded = (updated) => {
    setModal(null);
    setSuccess(`Seats updated for “${updated.name}”: ${updated.seatsAvailable} available.`);
    load();
  };

  const handleDelete = async (event) => {
    if (!window.confirm(`Delete “${event.name}”? This cannot be undone.`)) return;
    setError('');
    setSuccess('');
    try {
      await api.deleteEvent(event.id);
      setSuccess(`Event “${event.name}” deleted.`);
      load();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl font-bold sm:text-4xl">Manage events</h1>
          <p className="mt-1 text-slate-400">Create events, adjust details and capacity, or remove them.</p>
        </div>
        <button type="button" className="btn-primary" onClick={() => setModal({ type: 'form' })}>
          + New event
        </button>
      </div>

      <Notice kind="success" onClose={() => setSuccess('')}>
        {success}
      </Notice>
      <Notice kind="error" onClose={() => setError('')}>
        {error}
      </Notice>

      {loading ? (
        <p className="py-16 text-center text-slate-400">Loading events…</p>
      ) : events.length === 0 ? (
        <div className="card py-16 text-center">
          <p className="text-lg font-semibold">No upcoming events</p>
          <p className="mt-1 text-sm text-slate-400">Create the first one to get started.</p>
        </div>
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full min-w-[720px] text-left text-sm">
            <thead className="border-b border-white/10 text-xs uppercase tracking-wide text-slate-400">
              <tr>
                <th className="px-4 py-3">Event</th>
                <th className="px-4 py-3">When</th>
                <th className="px-4 py-3">Price</th>
                <th className="px-4 py-3">Seats left</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-white/5">
              {events.map((event) => (
                <tr key={event.id} className="hover:bg-white/[0.03]">
                  <td className="px-4 py-3">
                    <p className="font-semibold">{event.name}</p>
                    <p className="text-xs text-slate-500">
                      {event.code} &middot; {event.category} &middot; {event.venue}
                    </p>
                  </td>
                  <td className="px-4 py-3 text-slate-300">{formatDateTime(event.startsAt)}</td>
                  <td className="px-4 py-3">{formatPrice(event.price)}</td>
                  <td className="px-4 py-3">{event.seatsAvailable}</td>
                  <td className="px-4 py-3">
                    <div className="flex justify-end gap-2">
                      <button type="button" className="btn-ghost !px-3 !py-1.5" onClick={() => setModal({ type: 'seats', event })}>
                        Add seats
                      </button>
                      <button type="button" className="btn-ghost !px-3 !py-1.5" onClick={() => setModal({ type: 'form', event })}>
                        Edit
                      </button>
                      <button type="button" className="btn-danger !px-3 !py-1.5" onClick={() => handleDelete(event)}>
                        Delete
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {modal?.type === 'form' && (
        <EventFormModal event={modal.event} onClose={() => setModal(null)} onSaved={handleSaved} />
      )}
      {modal?.type === 'seats' && (
        <AddSeatsModal event={modal.event} onClose={() => setModal(null)} onSaved={handleSeatsAdded} />
      )}
    </div>
  );
}
