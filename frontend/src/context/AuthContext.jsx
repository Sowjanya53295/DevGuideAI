import { useEffect, useState } from "react";
import { apiRequest } from "../services/api";
import { AuthContext } from "./authContext";

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    async function restoreSession() {
      const token = localStorage.getItem("accessToken");

      if (!token) {
        setLoading(false);
        return;
      }

      try {
        const profile = await apiRequest("/auth/me");
        setUser(profile);
      } catch {
        localStorage.removeItem("accessToken");
        setUser(null);
      } finally {
        setLoading(false);
      }
    }

    restoreSession();
  }, []);

  async function login(email, password) {
    const result = await apiRequest("/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    });

    if (!result.accessToken) {
      throw new Error("Login response did not contain an access token.");
    }

    localStorage.setItem("accessToken", result.accessToken);

    try {
      const profile = await apiRequest("/auth/me");
      setUser(profile);
      return profile;
    } catch (error) {
      localStorage.removeItem("accessToken");
      throw error;
    }
  }

  async function register(fullName, email, password) {
    return apiRequest("/auth/register", {
      method: "POST",
      body: JSON.stringify({ fullName, email, password }),
    });
  }

  function logout() {
    localStorage.removeItem("accessToken");
    setUser(null);
  }

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}