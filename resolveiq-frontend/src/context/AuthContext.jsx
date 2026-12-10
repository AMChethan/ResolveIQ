import { useCallback, useEffect, useState } from "react";
import { authApi, getToken, setToken, setUnauthorizedHandler } from "../api/client";
import { AuthContext } from "./useAuth";

function readStoredUser() {
  try {
    const raw = localStorage.getItem("resolveiq_user");
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

function storeUser(user) {
  if (user) {
    localStorage.setItem("resolveiq_user", JSON.stringify(user));
  } else {
    localStorage.removeItem("resolveiq_user");
  }
}

export function AuthProvider({ children }) {
  const [token, setTokenState] = useState(() => getToken());
  const [user, setUser] = useState(() => readStoredUser());
  const [initializing, setInitializing] = useState(() => Boolean(getToken()));

  const clearSession = useCallback(() => {
    setToken("");
    storeUser(null);
    setTokenState("");
    setUser(null);
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(() => {
      clearSession();
    });
  }, [clearSession]);

  useEffect(() => {
    let cancelled = false;
    async function hydrateUser() {
      if (!token) {
        if (!cancelled) setInitializing(false);
        return;
      }
      try {
        const profile = await authApi.me();
        if (!cancelled) {
          setUser(profile);
          storeUser(profile);
        }
      } catch {
        if (!cancelled) {
          clearSession();
        }
      } finally {
        if (!cancelled) {
          setInitializing(false);
        }
      }
    }
    hydrateUser();
    return () => {
      cancelled = true;
    };
  }, [token, clearSession]);

  const login = async (email, password) => {
    const data = await authApi.login({
      email: email.trim(),
      password
    });

    if (!data?.token) {
      throw new Error("Authentication token missing from login response.");
    }

    const userProfile = {
      id: data.userId,
      fullName: data.fullName,
      email: data.email,
      role: data.role
    };

    setToken(data.token);
    storeUser(userProfile);
    setTokenState(data.token);
    setUser(userProfile);
    return userProfile;
  };

  const register = async (fullName, email, password) => {
    return authApi.register({
      fullName: fullName.trim(),
      email: email.trim(),
      password
    });
  };

  const logout = async () => {
    try {
      if (getToken()) {
        await authApi.logout();
      }
    } catch {
      // Clear local session regardless of network outcome
    } finally {
      clearSession();
    }
  };

  return (
    <AuthContext.Provider
      value={{
        token,
        user,
        isAuthenticated: Boolean(token && user),
        initializing,
        login,
        register,
        logout
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
