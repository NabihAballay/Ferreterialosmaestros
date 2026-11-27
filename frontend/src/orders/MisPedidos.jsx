import { useEffect, useState } from "react";
import { api } from "../api/client";

const money = (value) => new Intl.NumberFormat("es-CL", {
  style: "currency",
  currency: "CLP",
  maximumFractionDigits: 0,
}).format(Number(value) || 0);

export default function MisPedidos() {
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    api.orders.list()
      .then((result) => {
        if (active) setOrders(result);
      })
      .catch((requestError) => {
        if (active) setError(requestError.message || "No fue posible cargar tus pedidos.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, []);

  return <main className="container py-5">
    <p className="eyebrow">TU CUENTA</p>
    <h1 className="mb-4">Mis pedidos</h1>
    {loading && <div className="alert alert-info" role="status">Cargando tus pedidos...</div>}
    {error && <div className="alert alert-danger" role="alert">{error}</div>}
    {!loading && !error && orders.length === 0 && <p className="text-secondary">Todavía no tienes pedidos.</p>}
    {!loading && !error && orders.length > 0 && <div className="table-responsive admin-table">
      <table className="table align-middle">
        <thead><tr><th>Pedido</th><th>Fecha</th><th>Contacto</th><th>Total</th><th>Estado</th></tr></thead>
        <tbody>{orders.map((order) => <tr key={order.id}>
          <td>#{order.id}</td>
          <td>{new Date(order.fecha).toLocaleString("es-CL")}</td>
          <td>{order.nombreContacto}</td>
          <td>{money(order.total)}</td>
          <td>{order.estado.replaceAll("_", " ")}</td>
        </tr>)}</tbody>
      </table>
    </div>}
  </main>;
}
