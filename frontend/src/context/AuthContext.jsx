import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import apiClient from '../api/client';

const AuthContext = createContext(null);

const safeStorage = {
  get: (key) => (typeof localStorage !== 'undefined' && localStorage ? localStorage.getItem(key) : null),
  set: (key, val) => {
    if (typeof localStorage !== 'undefined' && localStorage) localStorage.setItem(key, val);
  },
  remove: (key) => {
    if (typeof localStorage !== 'undefined' && localStorage) localStorage.removeItem(key);
  }
};

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const saved = safeStorage.get('smartbank_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });
  const [token, setToken] = useState(() => safeStorage.get('smartbank_token'));

  const saveSession = useCallback((authData) => {
    const userObj = {
      role: authData.role,
      customerId: authData.customerId,
      fullName: authData.fullName,
      email: authData.email,
      primaryAccountNumber: authData.primaryAccountNumber,
      pinSet: authData.pinSet
    };
    safeStorage.set('smartbank_token', authData.token);
    safeStorage.set('smartbank_user', JSON.stringify(userObj));
    setToken(authData.token);
    setUser(userObj);
  }, []);

  const updateUserFlag = useCallback((patch) => {
    setUser((prev) => {
      if (!prev) return prev;
      const updated = { ...prev, ...patch };
      safeStorage.set('smartbank_user', JSON.stringify(updated));
      return updated;
    });
  }, []);

  const logout = useCallback(async () => {
    try {
      if (safeStorage.get('smartbank_token')) {
        await apiClient.post('/auth/logout');
      }
    } catch {
      // ignore logout error if token already expired
    } finally {
      safeStorage.remove('smartbank_token');
      safeStorage.remove('smartbank_user');
      setToken(null);
      setUser(null);
    }
  }, []);

  useEffect(() => {
    if (!token) return;
    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      if (payload.exp && payload.exp * 1000 < Date.now()) {
        logout();
      }
    } catch {
      logout();
    }
  }, [token, logout]);

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        isAuthenticated: Boolean(token && user),
        isAdmin: user?.role === 'ADMIN',
        isCustomer: user?.role === 'CUSTOMER',
        saveSession,
        updateUserFlag,
        logout
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
