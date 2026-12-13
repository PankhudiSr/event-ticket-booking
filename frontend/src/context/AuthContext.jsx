import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { SESSION_KEY, readStoredSession } from '../api/client.js';

const AuthContext = createContext(null);

/** Keeps the logged-in user and JWT in React state, mirrored to localStorage across reloads. */
export function AuthProvider({ children }) {
  const [session, setSession] = useState(readStoredSession);

  const login = useCallback((authResponse) => {
    const next = { token: authResponse.token, user: authResponse.user };
    localStorage.setItem(SESSION_KEY, JSON.stringify(next));
    setSession(next);
  }, []);

  const logout = useCallback(() => {
    localStorage.removeItem(SESSION_KEY);
    setSession(null);
  }, []);

  // The API client fires this when the server rejects our token (expired/invalid).
  useEffect(() => {
    window.addEventListener('auth:expired', logout);
    return () => window.removeEventListener('auth:expired', logout);
  }, [logout]);

  const value = useMemo(
    () => ({
      user: session?.user ?? null,
      isAdmin: session?.user?.role === 'ADMIN',
      login,
      logout,
    }),
    [session, login, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside <AuthProvider>');
  return context;
}
