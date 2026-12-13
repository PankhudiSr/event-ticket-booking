import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client.js';
import BookModal from '../components/BookModal.jsx';
import EventCard from '../components/EventCard.jsx';
import Notice from '../components/Notice.jsx';
import { CATEGORIES, endOfDayIso, startOfDayIso } from '../utils/format.js';

const EMPTY_FILTERS = { name: '', venue: '', category: '', fromDay: '', toDay: '', minPrice: '', maxPrice: '' };

/** Dashboard: all upcoming events with live search and filters. */
export default function EventsPage() {
  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [selected, setSelected] = useState(null);

  const filtersActive = Object.values(filters).some((value) => value !== '');

  const load = useCallback(async () => {
    setError('');
    try {
      const data = filtersActive
        ? await api.searchEvents({
            name: filters.name,
            venue: filters.venue,
            category: filters.category,
            from: startOfDayIso(filters.fromDay),
            to: endOfDayIso(filters.toDay),
            minPrice: filters.minPrice,
            maxPrice: filters.maxPrice,
          })
        : await api.listEvents();
      setEvents(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, [filters, filtersActive]);

  // Debounce so typing in a filter box does not fire a request per keystroke.
  useEffect(() => {
    const timer = setTimeout(load, 250);
    return () => clearTimeout(timer);
  }, [load]);

  const setFilter = (field) => (event) => setFilters({ ...filters, [field]: event.target.value });

  const handleBooked = (booking) => {
    setSelected(null);
    setSuccess(
      `Booked ${booking.tickets} ticket${booking.tickets === 1 ? '' : 's'} for ${booking.eventName}.`,
    );
    load();
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-display text-3xl font-bold sm:text-4xl">Upcoming events</h1>
        <p className="mt-1 text-slate-400">Find something worth leaving the house for.</p>
      </div>

      {success && (
        <Notice kind="success" onClose={() => setSuccess('')}>
          {success}{' '}
          <Link to="/bookings" className="font-semibold underline">
            View my bookings
          </Link>
        </Notice>
      )}
      <Notice kind="error">{error}</Notice>

      <section aria-label="Search and filters" className="card grid gap-3 p-4 sm:grid-cols-2 lg:grid-cols-4">
        <div>
          <label htmlFor="f-name" className="label">
            Event name
          </label>
          <input id="f-name" className="input" placeholder="Search by name" value={filters.name} onChange={setFilter('name')} />
        </div>
        <div>
          <label htmlFor="f-venue" className="label">
            Venue
          </label>
          <input id="f-venue" className="input" placeholder="Any venue" value={filters.venue} onChange={setFilter('venue')} />
        </div>
        <div>
          <label htmlFor="f-category" className="label">
            Category
          </label>
          <select id="f-category" className="input" value={filters.category} onChange={setFilter('category')}>
            <option value="">All categories</option>
            {CATEGORIES.map((category) => (
              <option key={category} value={category}>
                {category.charAt(0).toUpperCase() + category.slice(1)}
              </option>
            ))}
          </select>
        </div>
        <div className="flex items-end">
          <button
            type="button"
            className="btn-ghost w-full"
            disabled={!filtersActive}
            onClick={() => setFilters(EMPTY_FILTERS)}
          >
            Clear filters
          </button>
        </div>
        <div>
          <label htmlFor="f-from" className="label">
            From date
          </label>
          <input id="f-from" type="date" className="input" value={filters.fromDay} onChange={setFilter('fromDay')} />
        </div>
        <div>
          <label htmlFor="f-to" className="label">
            To date
          </label>
          <input id="f-to" type="date" className="input" value={filters.toDay} onChange={setFilter('toDay')} />
        </div>
        <div>
          <label htmlFor="f-min" className="label">
            Min price
          </label>
          <input id="f-min" type="number" min="0" step="0.01" className="input" placeholder="0" value={filters.minPrice} onChange={setFilter('minPrice')} />
        </div>
        <div>
          <label htmlFor="f-max" className="label">
            Max price
          </label>
          <input id="f-max" type="number" min="0" step="0.01" className="input" placeholder="Any" value={filters.maxPrice} onChange={setFilter('maxPrice')} />
        </div>
      </section>

      {loading ? (
        <p className="py-16 text-center text-slate-400">Loading events…</p>
      ) : events.length === 0 ? (
        <div className="card py-16 text-center">
          <p className="text-lg font-semibold">No events found</p>
          <p className="mt-1 text-sm text-slate-400">
            {filtersActive ? 'Try loosening your filters.' : 'Check back soon for new events.'}
          </p>
        </div>
      ) : (
        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {events.map((event) => (
            <EventCard key={event.id} event={event} onBook={setSelected} />
          ))}
        </div>
      )}

      {selected && <BookModal event={selected} onClose={() => setSelected(null)} onBooked={handleBooked} />}
    </div>
  );
}
