import { formatDateTime, formatPrice, hasStarted } from '../utils/format.js';

const CATEGORY_STYLES = {
  concert: 'from-fuchsia-500/40 to-violet-600/40 text-fuchsia-200',
  conference: 'from-sky-500/40 to-indigo-600/40 text-sky-200',
  sports: 'from-emerald-500/40 to-teal-600/40 text-emerald-200',
  theatre: 'from-amber-500/40 to-rose-600/40 text-amber-200',
};
const DEFAULT_STYLE = 'from-slate-500/40 to-slate-700/40 text-slate-200';

/** One event on the dashboard. The Book button is disabled for sold-out or already-started events. */
export default function EventCard({ event, onBook }) {
  const started = hasStarted(event);
  const soldOut = event.seatsAvailable <= 0;
  const canBook = event.bookable && !started;
  const buttonLabel = started ? 'Already started' : soldOut ? 'Sold out' : 'Book';
  const lowStock = !soldOut && event.seatsAvailable <= 10;

  return (
    <article className="card flex flex-col overflow-hidden transition hover:-translate-y-0.5 hover:border-violet-400/40">
      <div className={`flex items-center justify-between bg-gradient-to-br px-5 py-4 ${CATEGORY_STYLES[event.category] || DEFAULT_STYLE}`}>
        <span className="text-xs font-semibold uppercase tracking-widest">{event.category}</span>
        <span className="rounded-full bg-black/30 px-2.5 py-0.5 text-[11px] font-medium text-white/80">
          {event.code}
        </span>
      </div>

      <div className="flex flex-1 flex-col gap-3 p-5">
        <h3 className="font-display text-xl font-bold leading-snug">{event.name}</h3>
        <dl className="space-y-1.5 text-sm text-slate-400">
          <div className="flex gap-2">
            <dt aria-label="Venue">📍</dt>
            <dd>{event.venue}</dd>
          </div>
          <div className="flex gap-2">
            <dt aria-label="Date and time">🗓️</dt>
            <dd>{formatDateTime(event.startsAt)}</dd>
          </div>
        </dl>

        <div className="mt-auto flex items-end justify-between pt-3">
          <div>
            <p className="font-display text-2xl font-bold">{formatPrice(event.price)}</p>
            <p
              className={`text-xs ${
                soldOut ? 'text-rose-300' : lowStock ? 'text-amber-300' : 'text-slate-500'
              }`}
            >
              {soldOut ? 'No seats left' : `${event.seatsAvailable} seat${event.seatsAvailable === 1 ? '' : 's'} left`}
            </p>
          </div>
          <button type="button" className="btn-primary" disabled={!canBook} onClick={() => onBook(event)}>
            {buttonLabel}
          </button>
        </div>
      </div>
    </article>
  );
}
