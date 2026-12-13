import { useState } from 'react';
import { api } from '../api/client.js';
import { CATEGORIES, fromLocalInputValue, toLocalInputValue } from '../utils/format.js';
import Modal from './Modal.jsx';
import Notice from './Notice.jsx';

/**
 * Create (no `event` prop) or edit (with `event`) form for admins.
 * Seats can only be set when creating; afterwards capacity changes through "Add seats".
 */
export default function EventFormModal({ event, onClose, onSaved }) {
  const editing = Boolean(event);
  const [form, setForm] = useState({
    code: event?.code ?? '',
    name: event?.name ?? '',
    venue: event?.venue ?? '',
    category: event?.category ?? CATEGORIES[0],
    startsAt: event ? toLocalInputValue(event.startsAt) : '',
    price: event?.price ?? '',
    seats: '',
  });
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);

  const update = (field) => (e) => setForm({ ...form, [field]: e.target.value });

  const handleSubmit = async (submitEvent) => {
    submitEvent.preventDefault();
    setError('');
    setFieldErrors({});
    setSubmitting(true);
    const payload = {
      code: form.code,
      name: form.name,
      venue: form.venue,
      category: form.category,
      startsAt: fromLocalInputValue(form.startsAt),
      price: form.price,
      ...(editing ? {} : { seats: Number(form.seats) }),
    };
    try {
      const saved = editing ? await api.updateEvent(event.id, payload) : await api.createEvent(payload);
      onSaved(saved, editing);
    } catch (err) {
      setError(err.message);
      setFieldErrors(err.fieldErrors || {});
      setSubmitting(false);
    }
  };

  const text = (id, label, extra = {}) => (
    <div>
      <label htmlFor={`ef-${id}`} className="label">
        {label}
      </label>
      <input id={`ef-${id}`} required className="input" value={form[id]} onChange={update(id)} {...extra} />
      {fieldErrors[id] && <p className="mt-1 text-xs text-rose-300">{fieldErrors[id]}</p>}
    </div>
  );

  return (
    <Modal title={editing ? `Edit ${event.name}` : 'New event'} onClose={onClose}>
      <form onSubmit={handleSubmit} className="space-y-4">
        <Notice kind="error">{error}</Notice>
        <div className="grid gap-4 sm:grid-cols-2">
          {text('code', 'Event code', { maxLength: 50, placeholder: 'e.g. ROCK-2027' })}
          {text('name', 'Name')}
          {text('venue', 'Venue')}
          <div>
            <label htmlFor="ef-category" className="label">
              Category
            </label>
            <select id="ef-category" className="input" value={form.category} onChange={update('category')}>
              {CATEGORIES.map((category) => (
                <option key={category} value={category}>
                  {category.charAt(0).toUpperCase() + category.slice(1)}
                </option>
              ))}
            </select>
          </div>
          {text('startsAt', 'Date & time', { type: 'datetime-local' })}
          {text('price', 'Ticket price', { type: 'number', min: 0, step: '0.01' })}
          {!editing && text('seats', 'Seats available', { type: 'number', min: 0, step: 1 })}
        </div>
        {editing && (
          <p className="text-xs text-slate-500">
            Seats left: {event.seatsAvailable}. Use “Add seats” on the event list to change capacity.
          </p>
        )}
        <div className="flex justify-end gap-2 pt-2">
          <button type="button" className="btn-ghost" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" className="btn-primary" disabled={submitting}>
            {submitting ? 'Saving…' : editing ? 'Save changes' : 'Create event'}
          </button>
        </div>
      </form>
    </Modal>
  );
}
