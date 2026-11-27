import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { api, clearAccessToken, getAccessToken, setAccessToken, userFromToken } from "../api/client";

const SESSION_KEY = "flm_session_v1";
const AuthContext = createContext(null);

function datosPersistidos() {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY) || "null");
  } catch {
    return null;
  }
}

function guardarSesion(respuesta) {
  if (!respuesta?.token || !respuesta.email || !respuesta.nombre || !respuesta.rol) {
    throw new Error("La respuesta de autenticación está incompleta.");
  }
  const user = {
    name: respuesta.nombre,
    email: respuesta.email,
    role: respuesta.rol.toUpperCase(),
  };
  setAccessToken(respuesta.token);
  localStorage.setItem(SESSION_KEY, JSON.stringify({
    nombre: user.name,
    email: user.email,
    rol: user.role,
  }));
  return user;
}

export function AuthProvider({ children }) {
  const navigate = useNavigate();
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);
  const [notice, setNotice] = useState("");

  const login = useCallback(async (credentials) => {
    const authenticatedUser = guardarSesion(await api.auth.login(credentials));
    setUser(authenticatedUser);
    setNotice("");
    return authenticatedUser;
  }, []);

  const register = useCallback(async (registration) => {
    const authenticatedUser = guardarSesion(await api.auth.register(registration));
    setUser(authenticatedUser);
    setNotice("");
    return authenticatedUser;
  }, []);

  const logout = useCallback(() => {
    clearAccessToken();
    localStorage.removeItem(SESSION_KEY);
    setUser(null);
    setNotice("");
    navigate("/login", { replace: true });
  }, [navigate]);

  useEffect(() => {
    const handleExpiredSession = () => {
      clearAccessToken();
      localStorage.removeItem(SESSION_KEY);
      setUser(null);
      setNotice("Tu sesión expiró");
      navigate("/login", { replace: true, state: { notice: "Tu sesión expiró" } });
    };
    window.addEventListener("flm:session-expired", handleExpiredSession);
    return () => window.removeEventListener("flm:session-expired", handleExpiredSession);
  }, [navigate]);

  useEffect(() => {
    let active = true;
    const token = getAccessToken();
    if (!token) {
      setLoading(false);
      return () => { active = false; };
    }

    const tokenUser = userFromToken(token);
    if (!tokenUser) {
      clearAccessToken();
      localStorage.removeItem(SESSION_KEY);
      setNotice("Tu sesión expiró");
      setLoading(false);
      navigate("/login", { replace: true, state: { notice: "Tu sesión expiró" } });
      return () => { active = false; };
    }

    api.orders.list()
      .then(() => {
        if (!active) return;
        const saved = datosPersistidos();
        setUser({
          name: saved?.email === tokenUser.email ? saved.nombre || tokenUser.name : tokenUser.name,
          email: tokenUser.email,
          role: tokenUser.role.toUpperCase(),
        });
      })
      .catch((error) => {
        if (!active) return;
        if (error.status !== 401) {
          setNotice("No fue posible validar tu sesión con el servidor. Inicia sesión nuevamente.");
        }
        setUser(null);
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => { active = false; };
  }, [navigate]);

  const value = useMemo(() => ({
    user,
    loading,
    notice,
    login,
    register,
    logout,
  }), [user, loading, notice, login, register, logout]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth debe usarse dentro de AuthProvider.");
  return context;
}
