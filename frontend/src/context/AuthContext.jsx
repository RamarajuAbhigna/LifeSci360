// React Context Provider managing active user authentication states, logins, and logouts.
import { createContext, useContext, useEffect, useState, useCallback } from 'react';
import apiClient, { setAuthFailureHandler } from '../api/axios';
import { tokenStorage } from '../api/tokenStorage';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  const fetchProfile = useCallback(async () => {
    const { data } = await apiClient.get('/api/auth/me');
    setUser(data);
    return data;
  }, []);

  // Global helper to check protocol/resource ownership safely against username or full name
  const isCreator = useCallback(
    (createdBy) => {
      if (!user || !createdBy) return false;
      const cb = createdBy.toLowerCase().trim();
      const username = (user.username || '').toLowerCase().trim();
      const fullName = `${user.firstName || ''} ${user.lastName || ''}`.trim().toLowerCase();
      const name = (user.name || '').toLowerCase().trim();

      return cb === username || cb === fullName || cb === name;
    },
    [user]
  );

  useEffect(() => {
    // If the axios interceptor forces a logout (refresh failed), reflect
    // that in app state immediately instead of waiting for a re-render.
    setAuthFailureHandler(() => setUser(null));
  }, []);

  useEffect(() => {
    const hydrateSession = async () => {
      if (!tokenStorage.getAccessToken()) {
        setLoading(false);
        return;
      }
      try {
        await fetchProfile();
      } catch (err) {
        const msg = err.response?.data?.message || '';
        if (err.response?.status === 403 && (msg.includes('password change required') || msg.includes('First login'))) {
          const savedUser = localStorage.getItem('lifesci360-user');
          if (savedUser) {
            setUser({ ...JSON.parse(savedUser), passwordChangeRequired: true });
          } else {
            try {
              const token = tokenStorage.getAccessToken();
              const base64Url = token.split('.')[1];
              const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
              const decoded = JSON.parse(window.atob(base64));
              setUser({ username: decoded.sub, roleName: decoded.roles || decoded.role || null, passwordChangeRequired: true });
            } catch {
              setUser({ passwordChangeRequired: true });
            }
          }
        } else {
          tokenStorage.clearTokens();
          localStorage.removeItem('lifesci360-user');
          setUser(null);
        }
      } finally {
        setLoading(false);
      }
    };
    hydrateSession();
  }, [fetchProfile]);

  const login = useCallback(
    async (username, password) => {
      const { data } = await apiClient.post('/api/auth/login', {
        username,
        password,
      });
      tokenStorage.setTokens(data.token, data.refreshToken);
      const initialUser = {
        username: data.username,
        email: data.email,
        roleName: data.role,
        passwordChangeRequired: false
      };
      localStorage.setItem('lifesci360-user', JSON.stringify(initialUser));

      try {
        const profile = await fetchProfile();
        return profile;
      } catch (err) {
        const msg = err.response?.data?.message || '';
        if (err.response?.status === 403 && (msg.includes('password change required') || msg.includes('First login'))) {
          const tempUser = { ...initialUser, passwordChangeRequired: true };
          localStorage.setItem('lifesci360-user', JSON.stringify(tempUser));
          setUser(tempUser);
          return tempUser;
        }
        tokenStorage.clearTokens();
        localStorage.removeItem('lifesci360-user');
        throw err;
      }
    },
    [fetchProfile]
  );

  const logout = useCallback(async () => {
    try {
      await apiClient.post('/api/auth/logout');
    } catch {
      // Best-effort — the session is cleared client-side regardless.
    } finally {
      tokenStorage.clearTokens();
      localStorage.removeItem('lifesci360-user');
      setUser(null);
    }
  }, []);

  const value = {
    user,
    loading,
    isAuthenticated: !!user,
    login,
    logout,
    fetchProfile,
    isCreator, // Expose isCreator globally to the entire app
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within an AuthProvider');
  return ctx;
}