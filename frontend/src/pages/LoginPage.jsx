import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { api } from '../api/client.js';
import Notice from '../components/Notice.jsx';
import { useAuth } from '../context/AuthContext.jsx';

export default function LoginPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const destination = location.state?.from || '/';

  const [form, setForm] = useState({ email: '', password: '' });
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (user) return <Navigate to={destination} replace />;

  const update = (field) => (event) => setForm({ ...form, [field]: event.target.value });

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      login(await api.login(form));
      navigate(destination, { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="mx-auto grid max-w-4xl items-center gap-10 py-6 md:grid-cols-2">
      <div className="space-y-4">
        <p className="text-sm font-semibold uppercase tracking-widest text-violet-300">Live. Loud. Booked.</p>
        <h1 className="font-display text-4xl font-bold leading-tight sm:text-5xl">
          Your next great night starts here.
        </h1>
        <p className="text-slate-400">
          Browse upcoming concerts, conferences, matches and plays, and reserve your seats in a few clicks.
        </p>
      </div>

      <form onSubmit={handleSubmit} className="card space-y-4 p-6 shadow-glow">
        <h2 className="font-display text-2xl font-bold">Welcome back</h2>
        <Notice kind="error">{error}</Notice>
        <div>
          <label htmlFor="email" className="label">
            Email
          </label>
          <input
            id="email"
            type="email"
            required
            autoComplete="email"
            className="input"
            value={form.email}
            onChange={update('email')}
          />
        </div>
        <div>
          <label htmlFor="password" className="label">
            Password
          </label>
          <input
            id="password"
            type="password"
            required
            autoComplete="current-password"
            className="input"
            value={form.password}
            onChange={update('password')}
          />
        </div>
        <button type="submit" disabled={submitting} className="btn-primary w-full">
          {submitting ? 'Signing in…' : 'Log in'}
        </button>
        <p className="text-center text-sm text-slate-400">
          New here?{' '}
          <Link to="/register" className="font-semibold text-violet-300 hover:text-violet-200">
            Create an account
          </Link>
        </p>
      </form>
    </div>
  );
}
