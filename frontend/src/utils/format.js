const CURRENCY = import.meta.env.VITE_CURRENCY || 'USD';

export const CATEGORIES = ['concert', 'conference', 'sports', 'theatre'];

export function formatPrice(value) {
  return new Intl.NumberFormat(undefined, { style: 'currency', currency: CURRENCY }).format(Number(value));
}

export function formatDateTime(iso) {
  return new Date(iso).toLocaleString(undefined, {
    weekday: 'short',
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

/** ISO instant -> value for <input type="datetime-local"> in the browser's time zone. */
export function toLocalInputValue(iso) {
  const date = new Date(iso);
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

/** <input type="datetime-local"> value -> ISO instant for the API. */
export function fromLocalInputValue(value) {
  return new Date(value).toISOString();
}

/** Start/end of a yyyy-mm-dd day (browser time zone) as ISO instants, for date-range filters. */
export function startOfDayIso(day) {
  return day ? new Date(`${day}T00:00:00`).toISOString() : '';
}

export function endOfDayIso(day) {
  return day ? new Date(`${day}T23:59:59.999`).toISOString() : '';
}

export function hasStarted(event) {
  return new Date(event.startsAt).getTime() <= Date.now();
}
