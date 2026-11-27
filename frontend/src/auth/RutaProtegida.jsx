import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "./AuthContext";

export default function RutaProtegida({ children, rol }) {
  const { user, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return <main className="container py-5"><div role="status">Validando sesión...</div></main>;
  }
  if (!user) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }
  if (rol && user.role !== rol) {
    return <Navigate to="/403" replace />;
  }
  return children;
}
