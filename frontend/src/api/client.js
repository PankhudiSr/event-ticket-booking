// Thin wrapper around fetch for the EventHub REST API.
// - Adds the JWT from the stored session as a Bearer token.
// - Turns error responses into Error objects carrying the server's message and field errors.
// - Announces an expired/invalid session so the AuthContext can log the user out.

export const SESSION_KEY = 'eventhub.session';

export function readStoredSession() {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY)) || null;
  } catch {
    return null;
  }
}

async function request(path, { method = 'GET', body, auth = true } = {}) {
  const headers = { 'Content-Type': 'application/json' };
  const session = readStoredSession();
  if (auth && session?.token) {
    headers.Authorization = `Bearer ${session.token}`;
  }

  let response;
  try {
    response = await fetch(`/api${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new Error('Cannot reach the server. Is the API running?');
  }

  if (response.status === 204) return null;
  const data = await response.json().catch(() => null);

  if (!response.ok) {
    if (response.status === 401 && auth && session?.token) {
      window.dispatchEvent(new Event('auth:expired'));
    }
    const error = new Error(data?.message || `Request failed (${response.status})`);
    error.status = response.status;
    error.fieldErrors = data?.fieldErrors || {};
    throw error;
  }
  return data;
}

function toQuery(params) {
  const query = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && String(value).trim() !== '') {
      query.set(key, String(value).trim());
    }
  });
  const text = query.toString();
  return text ? `?${text}` : '';
}

export const api = {
  register: (payload) => request('/auth/register', { method: 'POST', body: payload, auth: false }),
  login: (payload) => request('/auth/login', { method: 'POST', body: payload, auth: false }),

  listEvents: () => request('/events'),
  searchEvents: (filters) => request(`/events/search${toQuery(filters)}`),
  createEvent: (payload) => request('/events', { method: 'POST', body: payload }),
  updateEvent: (id, payload) => request(`/events/${id}`, { method: 'PUT', body: payload }),
  deleteEvent: (id) => request(`/events/${id}`, { method: 'DELETE' }),
  addSeats: (id, seats) => request(`/events/${id}/add-seats`, { method: 'POST', body: { seats } }),

  book: (id, tickets) => request(`/events/${id}/book`, { method: 'POST', body: { tickets } }),
  myBookings: () => request('/bookings/me'),
  cancelBooking: (id) => request(`/bookings/${id}/cancel`, { method: 'POST', body: {} }),
};
