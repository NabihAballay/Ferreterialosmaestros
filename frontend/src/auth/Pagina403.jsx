import { Link } from "react-router-dom";

export default function Pagina403() {
  return <main className="container py-5 text-center">
    <p className="eyebrow">ACCESO RESTRINGIDO</p>
    <h1>403 · No tienes permiso para ver esta página</h1>
    <p className="text-secondary">Tu cuenta no tiene el rol necesario para acceder a este contenido.</p>
    <Link className="btn btn-primary" to="/">Volver al inicio</Link>
  </main>;
}
