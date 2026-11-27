import { useCallback, useEffect, useMemo, useState } from "react";
import { Link, NavLink, Navigate, Route, Routes, useLocation, useNavigate } from "react-router-dom";
import { api } from "./api/client";
import { addToCart, cartTotal, clearCart, getCart, saveCart } from "./services/store";
import { useAuth } from "./auth/AuthContext";
import RutaProtegida from "./auth/RutaProtegida";
import Pagina403 from "./auth/Pagina403";
import MisPedidos from "./orders/MisPedidos";

const money = (value) => new Intl.NumberFormat("es-CL", {
  style: "currency",
  currency: "CLP",
  maximumFractionDigits: 0,
}).format(Number(value) || 0);

const estadosPedido = ["RECIBIDO", "EN_PREPARACION", "LISTO", "DESPACHADO", "ENTREGADO", "CANCELADO"];

function productoDesdeApi(producto) {
  return {
    id: producto.id,
    code: producto.codigo,
    name: producto.nombre,
    brand: producto.marca,
    unit: producto.unidad,
    purchasePrice: producto.precioCompra,
    price: producto.precio,
    stock: producto.stock,
    minStock: producto.stockMinimo,
    offer: producto.oferta,
    image: producto.imagen,
    categoryId: producto.categoriaId,
    category: producto.categoria,
    subcategory: producto.subcategoria,
  };
}

function mensajeError(error) {
  if (error?.details?.length) {
    return error.details.map(({ campo, mensaje }) => `${campo}: ${mensaje}`).join(" ");
  }
  return error?.message || "No fue posible completar la solicitud. Intenta nuevamente.";
}

function Cargando({ mensaje = "Cargando..." }) {
  return <div className="alert alert-info d-flex align-items-center gap-2" role="status">
    <span className="spinner-border spinner-border-sm" aria-hidden="true" />
    {mensaje}
  </div>;
}

function Header({ count, user, onLogout }) {
  const [menuOpen, setMenuOpen] = useState(false);
  return <header className="site-header">
    <nav className="navbar navbar-expand-lg navbar-dark container py-3">
      <Link className="navbar-brand d-flex align-items-center gap-2" to="/">
        <span className="brand-icon"><i className="bi bi-tools" /></span>
        <span>FERRETERÍA <strong>LOS MAESTROS</strong><small className="d-block brand-subtitle">Materiales y herramientas · La Serena</small></span>
      </Link>
      <button className="navbar-toggler" aria-label="Abrir menú" onClick={() => setMenuOpen(!menuOpen)}><span className="navbar-toggler-icon" /></button>
      <div className={`navbar-collapse ${menuOpen ? "show" : "collapse"}`}>
        <div className="navbar-nav ms-auto align-items-lg-center gap-lg-2">
          <NavLink onClick={() => setMenuOpen(false)} className="nav-link" to="/">Inicio</NavLink>
          <NavLink onClick={() => setMenuOpen(false)} className="nav-link" to="/categorias">Categorías</NavLink>
          <NavLink onClick={() => setMenuOpen(false)} className="nav-link" to="/ofertas">Ofertas</NavLink>
          <NavLink onClick={() => setMenuOpen(false)} className="nav-link" to="/informacion">Información</NavLink>
          <NavLink onClick={() => setMenuOpen(false)} className="nav-link cart-link" to="/carrito"><i className="bi bi-cart3 me-1" /> Carrito <span className="cart-count">{count}</span></NavLink>
          {user?.role === "ADMIN" && <NavLink onClick={() => setMenuOpen(false)} className="nav-link" to="/admin"><i className="bi bi-gear me-1" /> Administración</NavLink>}
          {user && <NavLink onClick={() => setMenuOpen(false)} className="nav-link" to="/mis-pedidos">Mis pedidos</NavLink>}
          {user
            ? <><span className="nav-link small text-white-50">{user.name} · {user.role === "ADMIN" ? "Admin" : "Cliente"}</span><button className="btn btn-sm btn-outline-light ms-lg-2" onClick={onLogout}>Cerrar sesión</button></>
            : <NavLink onClick={() => setMenuOpen(false)} className="btn btn-sm btn-outline-light ms-lg-2" to="/login">Iniciar sesión</NavLink>}
        </div>
      </div>
    </nav>
  </header>;
}

function ProductCard({ product, onAdd }) {
  return <article className="product-card h-100">
    <div className="product-visual">
      <img src={product.image} alt={`Imagen de ${product.name}`} loading="lazy" onError={(event) => { event.currentTarget.style.display = "none"; }} />
    </div>
    <div className="product-card-body p-3 d-flex flex-column">
      <div className="d-flex justify-content-between gap-2 mb-2">
        <span className="category-chip">{product.category}</span>
        {product.offer && <span className="offer-chip">Oferta</span>}
      </div>
      <h3 className="product-title">{product.name}</h3>
      <p className="product-meta mb-2">{product.brand} · {product.unit} · Código {product.code}</p>
      <div className="mt-auto">
        <p className="product-price mb-1" aria-label={`Precio de venta ${money(product.price)}`}>
          <span className="price-label">Precio de venta:</span> {money(product.price)}
        </p>
        <p className={`stock-label ${product.stock <= product.minStock ? "stock-low" : ""}`}>
          {product.stock > 0 ? `Stock: ${product.stock}` : "Agotado"}
        </p>
        <button className="btn btn-primary w-100" onClick={() => onAdd(product)} disabled={product.stock <= 0}>
          <i className="bi bi-cart-plus me-2" />Agregar al carrito
        </button>
      </div>
    </div>
  </article>;
}

function Catalog({ products, categories, loading, error, onRetry, onAdd, offersOnly = false }) {
  const [search, setSearch] = useState("");
  const [category, setCategory] = useState("");
  const [sort, setSort] = useState("name");
  const shown = useMemo(() => products
    .filter((product) => !offersOnly || product.offer)
    .filter((product) => !category || product.category === category)
    .filter((product) => `${product.name} ${product.code} ${product.brand} ${product.subcategory}`.toLowerCase().includes(search.toLowerCase()))
    .sort((a, b) => sort === "price-asc"
      ? a.price - b.price
      : sort === "price-desc"
        ? b.price - a.price
        : a.name.localeCompare(b.name, "es")), [products, search, category, sort, offersOnly]);

  return <section className="container py-5">
    <div className="section-heading mb-4">
      <div>
        <p className="eyebrow">{offersOnly ? "PRECIOS ESPECIALES" : "CATÁLOGO"}</p>
        <h1>{offersOnly ? "Ofertas de la ferretería" : "Encuentra lo que necesitas"}</h1>
        <p className="text-secondary mb-0">Consulta productos, precios y disponibilidad de forma rápida.</p>
      </div>
      <span className="results-count">{shown.length} productos</span>
    </div>
    <div className="filter-panel row g-3 mb-4">
      <div className="col-12 col-md-5">
        <label className="form-label" htmlFor="search">Buscar producto</label>
        <div className="input-group">
          <span className="input-group-text"><i className="bi bi-search" /></span>
          <input id="search" className="form-control" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Nombre, código o marca" />
        </div>
      </div>
      <div className="col-12 col-md-4">
        <label className="form-label" htmlFor="category">Categoría</label>
        <select id="category" className="form-select" value={category} onChange={(event) => setCategory(event.target.value)}>
          <option value="">Todas las categorías</option>
          {categories.map((item) => <option key={item.id} value={item.nombre}>{item.nombre}</option>)}
        </select>
      </div>
      <div className="col-12 col-md-3">
        <label className="form-label" htmlFor="sort">Ordenar por</label>
        <select id="sort" className="form-select" value={sort} onChange={(event) => setSort(event.target.value)}>
          <option value="name">Nombre</option>
          <option value="price-asc">Precio: menor a mayor</option>
          <option value="price-desc">Precio: mayor a menor</option>
        </select>
      </div>
    </div>
    {error && <div className="alert alert-danger" role="alert">{error} <button className="btn btn-sm btn-outline-danger ms-2" onClick={onRetry}>Reintentar</button></div>}
    {loading && <Cargando mensaje="Consultando catálogo y categorías..." />}
    {!loading && !error && shown.length > 0 && <div className="row g-4">
      {shown.map((product) => <div className="col-12 col-sm-6 col-lg-4 col-xl-3" key={product.id}>
        <ProductCard product={product} onAdd={onAdd} />
      </div>)}
    </div>}
    {!loading && !error && shown.length === 0 && <div className="empty-state">
      <i className="bi bi-search" /><h2>No encontramos productos</h2>
      <p>Prueba con otro nombre o selecciona otra categoría.</p>
      <button className="btn btn-outline-primary" onClick={() => { setSearch(""); setCategory(""); }}>Limpiar filtros</button>
    </div>}
  </section>;
}

function Home({ products, categories, loading, error, onRetry, onAdd }) {
  return <>
    <section className="hero"><div className="container hero-content"><div className="hero-copy"><span className="hero-tag"><i className="bi bi-check-circle me-2" />Tu proyecto, bien equipado</span><h1>Todo para construir.<br /><span>Todo para avanzar.</span></h1><p>Materiales, herramientas y soluciones para tu hogar y obra. Consulta nuestro catálogo antes de venir a la tienda.</p><div className="d-flex flex-wrap gap-3"><Link className="btn btn-primary btn-lg" to="/categorias">Ver catálogo <i className="bi bi-arrow-right ms-2" /></Link><Link className="btn btn-outline-light btn-lg" to="/informacion">Cómo comprar</Link></div><div className="hero-stats"><div><strong>22 años</strong><span>de experiencia</span></div><div><strong>La Serena</strong><span>Región de Coquimbo</span></div><div><strong>Stock visible</strong><span>consulta fácil</span></div></div></div><div className="hero-art"><div className="hero-circle"><i className="bi bi-tools" /></div><div className="floating-card"><i className="bi bi-box-seam" /> Materiales para tu obra</div></div></div></section>
    <section className="container py-5">
      <div className="section-heading mb-4"><div><p className="eyebrow">COMPRA INTELIGENTE</p><h2>Explora por categoría</h2><p className="text-secondary mb-0">Encuentra rápidamente lo que necesitas para tu proyecto.</p></div><Link to="/categorias" className="text-link">Ver todo el catálogo <i className="bi bi-arrow-right" /></Link></div>
      {error && <div className="alert alert-danger" role="alert">{error} <button className="btn btn-sm btn-outline-danger ms-2" onClick={onRetry}>Reintentar</button></div>}
      {loading && <Cargando mensaje="Cargando categorías..." />}
      {!loading && !error && <div className="row g-3">{categories.slice(0, 6).map((item, index) => <div className="col-6 col-md-4 col-lg-2" key={item.id}><Link className="category-tile" to="/categorias"><span className="category-icon"><i className={`bi ${["bi-bricks", "bi-paint-bucket", "bi-hammer", "bi-lightning-charge", "bi-wrench-adjustable", "bi-plug"][index % 6]}`} /></span><strong>{item.nombre}</strong><small>Explorar productos</small></Link></div>)}</div>}
    </section>
    <Catalog products={products.slice(0, 12)} categories={categories} loading={loading} error={error} onRetry={onRetry} onAdd={onAdd} />
    <section className="benefit-band"><div className="container row g-4 mx-auto"><div className="col-md-4"><i className="bi bi-search" /> <strong>Consulta sin llamar</strong><p>Revisa el catálogo y el stock disponible antes de visitarnos.</p></div><div className="col-md-4"><i className="bi bi-cart-check" /> <strong>Prepara tu pedido</strong><p>Agrega productos al carrito y revisa el resumen de compra.</p></div><div className="col-md-4"><i className="bi bi-person-workspace" /> <strong>Para tu obra</strong><p>Una experiencia sencilla para particulares y contratistas.</p></div></div></section>
  </>;
}

export function Cart({ cart, products, setCart }) {
  const navigate = useNavigate();
  const change = (id, quantity) => {
    if (quantity <= 0) {
      const next = cart.filter((item) => item.id !== id);
      saveCart(next);
      setCart(next);
      return;
    }
    const stored = cart.find((item) => item.id === id);
    const product = products.find((item) => item.id === id || item.code === stored?.code) || stored;
    const next = cart.map((item) => item.id === id
      ? { ...product, quantity: Math.min(Math.max(1, Number(quantity) || 1), Number(product.stock) || 1) }
      : item);
    saveCart(next);
    setCart(next);
  };

  return <main className="container py-5"><p className="eyebrow">TU PEDIDO</p><h1 className="mb-4">Carrito de compras</h1>
    {cart.length === 0 ? <div className="empty-state"><i className="bi bi-cart3" /><h2>Tu carrito está vacío</h2><p>Agrega productos del catálogo para preparar tu pedido.</p><Link className="btn btn-primary" to="/categorias">Ir al catálogo</Link></div>
      : <div className="row g-4"><div className="col-lg-8"><div className="cart-list">{cart.map((item) => <div className="cart-row" key={item.id}><div className="cart-product-icon">{item.image ? <img src={item.image} alt={item.name} /> : <i className="bi bi-box-seam" />}</div><div className="flex-grow-1"><h3>{item.name}</h3><small>{item.code} · {money(item.price)} por {item.unit}</small><div className="quantity-control mt-2"><button aria-label={`Restar ${item.name}`} onClick={() => change(item.id, item.quantity - 1)}>-</button><span>{item.quantity}</span><button aria-label={`Sumar ${item.name}`} onClick={() => change(item.id, item.quantity + 1)} disabled={item.quantity >= item.stock}>+</button><button className="remove-item" onClick={() => change(item.id, 0)}>Eliminar</button></div></div><strong>{money(item.price * item.quantity)}</strong></div>)}</div><button className="btn btn-link mt-3" onClick={() => { clearCart(); setCart([]); }}>Vaciar carrito</button></div><div className="col-lg-4"><div className="summary-card"><h2>Resumen</h2><div className="summary-line"><span>Productos</span><span>{cart.reduce((total, item) => total + item.quantity, 0)}</span></div><div className="summary-line"><span>Subtotal estimado</span><strong>{money(cartTotal(cart))}</strong></div><p className="summary-note">El total definitivo y la disponibilidad se confirman al enviar el pedido.</p><button className="btn btn-primary btn-lg w-100" onClick={() => navigate("/checkout")}>Continuar compra <i className="bi bi-arrow-right ms-2" /></button></div></div></div>}
  </main>;
}

function Checkout({ cart, user, setCart }) {
  const navigate = useNavigate();
  const [error, setError] = useState("");
  const [serverDetails, setServerDetails] = useState([]);
  const [submitting, setSubmitting] = useState(false);
  const [done, setDone] = useState(null);
  const [form, setForm] = useState({
    name: user.name || "",
    email: user.email || "",
    phone: "",
    delivery: "retiro",
    address: "",
    commune: "La Serena",
    payment: "transferencia",
  });
  const update = (event) => setForm({ ...form, [event.target.name]: event.target.type === "checkbox" ? event.target.checked : event.target.value });

  const submit = async (event) => {
    event.preventDefault();
    setError("");
    setServerDetails([]);
    if (!cart.length) {
      setError("El carrito está vacío.");
      return;
    }
    if (!form.name.trim() || !form.email.trim() || !form.phone.trim()) {
      setError("Completa nombre, correo y teléfono.");
      return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) {
      setError("Ingresa un correo electrónico válido.");
      return;
    }
    if (!/^[+0-9\s()-]{8,}$/.test(form.phone)) {
      setError("Ingresa un teléfono válido.");
      return;
    }
    if (form.delivery === "despacho" && !form.address.trim()) {
      setError("Indica la dirección para el despacho.");
      return;
    }

    setSubmitting(true);
    try {
      const pedido = await api.orders.create({
        nombreContacto: form.name.trim(),
        emailContacto: form.email.trim(),
        telefonoContacto: form.phone.trim(),
        tipoEntrega: form.delivery === "despacho" ? "DESPACHO" : "RETIRO",
        direccion: form.address.trim(),
        comuna: form.commune.trim(),
        formaPago: form.payment,
        productos: cart.map((item) => ({ codigoProducto: item.code, cantidad: item.quantity })),
      });
      setDone(pedido);
      clearCart();
      setCart([]);
    } catch (requestError) {
      setError(mensajeError(requestError));
      setServerDetails(requestError.details || []);
    } finally {
      setSubmitting(false);
    }
  };

  if (done) return <main className="container py-5"><div className="success-panel"><div className="success-icon"><i className="bi bi-check-lg" /></div><p className="eyebrow">PEDIDO REGISTRADO</p><h1>¡Gracias por tu compra!</h1><p>El servidor confirmó tu pedido.</p><div className="order-number">Número de pedido: <strong>{done.id}</strong></div><p className="text-secondary">Total: <strong>{money(done.total)}</strong> · Estado: {done.estado}</p><button className="btn btn-primary" onClick={() => navigate("/")}>Volver a la tienda</button></div></main>;

  return <main className="container py-5"><p className="eyebrow">ÚLTIMO PASO</p><h1 className="mb-2">Datos para tu pedido</h1><p className="text-secondary mb-4">Completa tus datos y elige cómo recibir los productos.</p><div className="row g-4"><div className="col-lg-8"><form className="checkout-form" onSubmit={submit} noValidate><h2>Datos de contacto</h2>{error && <div className="alert alert-danger" role="alert"><p className="mb-1">{error}</p>{serverDetails.length > 0 && <ul className="mb-0">{serverDetails.map((detail) => <li key={`${detail.campo}-${detail.mensaje}`}>{detail.campo}: {detail.mensaje}</li>)}</ul>}</div>}<div className="row g-3"><div className="col-md-6"><label className="form-label" htmlFor="name">Nombre completo *</label><input id="name" name="name" className="form-control" value={form.name} onChange={update} required minLength="3" /></div><div className="col-md-6"><label className="form-label" htmlFor="email">Correo electrónico *</label><input id="email" name="email" type="email" className="form-control" value={form.email} onChange={update} required /></div><div className="col-md-6"><label className="form-label" htmlFor="phone">Teléfono *</label><input id="phone" name="phone" className="form-control" value={form.phone} onChange={update} required placeholder="+56 9 1234 5678" /></div></div><hr /><h2>Entrega</h2><div className="delivery-options"><label className={`delivery-option ${form.delivery === "retiro" ? "selected" : ""}`}><input type="radio" name="delivery" value="retiro" checked={form.delivery === "retiro"} onChange={update} /> <i className="bi bi-shop" /> <span><strong>Retiro en tienda</strong><small>Ferretería Los Maestros, La Serena</small></span></label><label className={`delivery-option ${form.delivery === "despacho" ? "selected" : ""}`}><input type="radio" name="delivery" value="despacho" checked={form.delivery === "despacho"} onChange={update} /> <i className="bi bi-truck" /> <span><strong>Despacho a domicilio</strong><small>Coordinación de cobertura y costo pendiente</small></span></label></div>{form.delivery === "despacho" && <div className="row g-3 mt-1"><div className="col-md-8"><label className="form-label" htmlFor="address">Dirección de obra *</label><input id="address" name="address" className="form-control" value={form.address} onChange={update} required /></div><div className="col-md-4"><label className="form-label" htmlFor="commune">Comuna</label><input id="commune" name="commune" className="form-control" value={form.commune} onChange={update} /></div></div>}<hr /><h2>Forma de pago</h2><select className="form-select" name="payment" value={form.payment} onChange={update}><option value="transferencia">Transferencia (simulada)</option><option value="tienda">Pago en tienda</option><option value="cuenta">Cuenta corriente (sujeta a validación)</option></select><button className="btn btn-primary btn-lg mt-4" type="submit" disabled={submitting}>{submitting ? "Enviando pedido..." : "Confirmar pedido"} <i className={`bi ${submitting ? "bi-hourglass-split" : "bi-check2-circle"} ms-2`} /></button><p className="small text-secondary mt-2">El stock y total se validan en el servidor. No se realiza un cobro real.</p></form></div><div className="col-lg-4"><div className="summary-card"><h2>Tu resumen</h2>{cart.map((item) => <div className="summary-line" key={item.id}><span>{item.quantity} × {item.name}</span><span>{money(item.price * item.quantity)}</span></div>)}<hr /><div className="summary-line"><strong>Total estimado</strong><strong>{money(cartTotal(cart))}</strong></div></div></div></div></main>;
}

const productoVacio = () => ({
  codigo: "",
  nombre: "",
  marca: "",
  unidad: "Unidad",
  precioCompra: 0,
  precio: 0,
  stock: 0,
  stockMinimo: 0,
  oferta: false,
  imagen: "",
  categoriaId: "",
  subcategoria: "",
});

function Admin({ products, categories, loading, loadError, onRetry, setProducts }) {
  const [query, setQuery] = useState("");
  const [form, setForm] = useState(productoVacio);
  const [editingId, setEditingId] = useState(null);
  const [orders, setOrders] = useState([]);
  const [ordersLoading, setOrdersLoading] = useState(true);
  const [ordersError, setOrdersError] = useState("");
  const [saving, setSaving] = useState(false);
  const [busyOrderId, setBusyOrderId] = useState(null);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const loadOrders = useCallback(async () => {
    setOrdersLoading(true);
    setOrdersError("");
    try {
      setOrders(await api.orders.list());
    } catch (requestError) {
      setOrdersError(mensajeError(requestError));
    } finally {
      setOrdersLoading(false);
    }
  }, []);

  useEffect(() => { loadOrders(); }, [loadOrders]);

  const filtered = products.filter((product) => `${product.name} ${product.code}`.toLowerCase().includes(query.toLowerCase()));
  const updateForm = (event) => {
    const { name, value, type, checked } = event.target;
    setForm((current) => ({ ...current, [name]: type === "checkbox" ? checked : value }));
  };

  const editProduct = (product) => {
    setEditingId(product.id);
    setForm({
      codigo: product.code,
      nombre: product.name,
      marca: product.brand,
      unidad: product.unit,
      precioCompra: product.purchasePrice,
      precio: product.price,
      stock: product.stock,
      stockMinimo: product.minStock,
      oferta: product.offer,
      imagen: product.image || "",
      categoriaId: String(product.categoryId),
      subcategoria: product.subcategory,
    });
    setError("");
    setMessage("");
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const submitProduct = async (event) => {
    event.preventDefault();
    setError("");
    setMessage("");
    setSaving(true);
    const payload = {
      ...form,
      codigo: form.codigo.trim(),
      nombre: form.nombre.trim(),
      marca: form.marca.trim(),
      unidad: form.unidad.trim(),
      precioCompra: Number(form.precioCompra),
      precio: Number(form.precio),
      stock: Number(form.stock),
      stockMinimo: Number(form.stockMinimo),
      oferta: Boolean(form.oferta),
      imagen: form.imagen.trim(),
      categoriaId: Number(form.categoriaId),
      subcategoria: form.subcategoria.trim(),
    };
    try {
      const saved = editingId
        ? await api.products.update(editingId, payload)
        : await api.products.create(payload);
      const normalized = productoDesdeApi(saved);
      setProducts((current) => editingId
        ? current.map((product) => product.id === editingId ? normalized : product)
        : [...current, normalized]);
      setMessage(editingId ? "Producto actualizado en el servidor." : "Producto creado en el servidor.");
      setForm(productoVacio());
      setEditingId(null);
    } catch (requestError) {
      setError(mensajeError(requestError));
    } finally {
      setSaving(false);
    }
  };

  const deleteProduct = async (product) => {
    if (!window.confirm(`¿Eliminar ${product.name}?`)) return;
    setError("");
    setMessage("");
    try {
      await api.products.delete(product.id);
      setProducts((current) => current.filter((item) => item.id !== product.id));
      setMessage("Producto eliminado del servidor.");
      if (editingId === product.id) {
        setEditingId(null);
        setForm(productoVacio());
      }
    } catch (requestError) {
      setError(mensajeError(requestError));
    }
  };

  const updateOrderStatus = async (orderId, estado) => {
    setError("");
    setBusyOrderId(orderId);
    try {
      const updated = await api.orders.changeStatus(orderId, estado);
      setOrders((current) => current.map((order) => order.id === orderId ? updated : order));
      setMessage(`Pedido #${orderId}: estado actualizado.`);
    } catch (requestError) {
      setError(mensajeError(requestError));
    } finally {
      setBusyOrderId(null);
    }
  };

  return <main className="container py-5">
    <p className="eyebrow">PANEL DE CONTROL</p><h1>Administración</h1>
    {error && <div className="alert alert-danger" role="alert">{error}</div>}
    {message && <div className="alert alert-success" role="status">{message}</div>}
    {loadError && <div className="alert alert-danger" role="alert">{loadError} <button className="btn btn-sm btn-outline-danger ms-2" onClick={onRetry}>Reintentar catálogo</button></div>}
    <section className="checkout-form mb-5">
      <h2>{editingId ? "Editar producto" : "Crear producto"}</h2>
      <form onSubmit={submitProduct}>
        <div className="row g-3">
          <div className="col-md-3"><label className="form-label" htmlFor="product-code">Código</label><input id="product-code" name="codigo" className="form-control" value={form.codigo} onChange={updateForm} required maxLength="30" /></div>
          <div className="col-md-6"><label className="form-label" htmlFor="product-name">Nombre</label><input id="product-name" name="nombre" className="form-control" value={form.nombre} onChange={updateForm} required /></div>
          <div className="col-md-3"><label className="form-label" htmlFor="product-brand">Marca</label><input id="product-brand" name="marca" className="form-control" value={form.marca} onChange={updateForm} required /></div>
          <div className="col-md-3"><label className="form-label" htmlFor="product-unit">Unidad</label><input id="product-unit" name="unidad" className="form-control" value={form.unidad} onChange={updateForm} required /></div>
          <div className="col-md-3"><label className="form-label" htmlFor="product-purchase-price">Precio compra</label><input id="product-purchase-price" name="precioCompra" type="number" min="0" step="1" className="form-control" value={form.precioCompra} onChange={updateForm} required /></div>
          <div className="col-md-3"><label className="form-label" htmlFor="product-price">Precio venta</label><input id="product-price" name="precio" type="number" min="0" step="1" className="form-control" value={form.precio} onChange={updateForm} required /></div>
          <div className="col-md-3"><label className="form-label" htmlFor="product-stock">Stock</label><input id="product-stock" name="stock" type="number" min="0" step="1" className="form-control" value={form.stock} onChange={updateForm} required /></div>
          <div className="col-md-3"><label className="form-label" htmlFor="product-min-stock">Stock mínimo</label><input id="product-min-stock" name="stockMinimo" type="number" min="0" step="1" className="form-control" value={form.stockMinimo} onChange={updateForm} required /></div>
          <div className="col-md-3"><label className="form-label" htmlFor="product-category">Categoría</label><select id="product-category" name="categoriaId" className="form-select" value={form.categoriaId} onChange={updateForm} required><option value="">Selecciona una categoría</option>{categories.map((category) => <option key={category.id} value={category.id}>{category.nombre}</option>)}</select></div>
          <div className="col-md-3"><label className="form-label" htmlFor="product-subcategory">Subcategoría</label><input id="product-subcategory" name="subcategoria" className="form-control" value={form.subcategoria} onChange={updateForm} required /></div>
          <div className="col-md-6"><label className="form-label" htmlFor="product-image">Ruta de imagen</label><input id="product-image" name="imagen" className="form-control" value={form.imagen} onChange={updateForm} /></div>
          <div className="col-md-3 d-flex align-items-end"><div className="form-check mb-2"><input id="product-offer" name="oferta" type="checkbox" className="form-check-input" checked={form.oferta} onChange={updateForm} /><label className="form-check-label" htmlFor="product-offer">Producto en oferta</label></div></div>
        </div>
        <div className="d-flex gap-2 mt-4"><button className="btn btn-primary" type="submit" disabled={saving || loading || categories.length === 0}>{saving ? "Guardando..." : editingId ? "Guardar cambios" : "Crear producto"}</button>{editingId && <button className="btn btn-outline-secondary" type="button" onClick={() => { setEditingId(null); setForm(productoVacio()); }}>Cancelar edición</button>}</div>
      </form>
    </section>

    <section>
      <div className="section-heading mb-3"><div><h2>Productos</h2><p className="text-secondary">Los cambios se guardan en la API.</p></div><div className="col-md-5"><label className="visually-hidden" htmlFor="admin-search">Buscar producto</label><input id="admin-search" className="form-control" value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Buscar por nombre o código" /></div></div>
      {loading && <Cargando mensaje="Cargando productos..." />}
      {!loading && !loadError && <div className="table-responsive admin-table"><table className="table align-middle"><thead><tr><th>Código</th><th>Producto</th><th>Precio CLP</th><th>Stock</th><th>Acciones</th></tr></thead><tbody>{filtered.map((product) => <tr key={product.id}><td>{product.code}</td><td>{product.name}<small className="d-block text-secondary">{product.category}</small></td><td>{money(product.price)}</td><td><span className={`badge ${product.stock <= product.minStock ? "text-bg-warning" : "text-bg-success"}`}>{product.stock}</span></td><td className="text-nowrap"><button className="btn btn-sm btn-outline-primary me-2" onClick={() => editProduct(product)}>Editar</button><button className="btn btn-sm btn-outline-danger" onClick={() => deleteProduct(product)}>Eliminar</button></td></tr>)}</tbody></table></div>}
      {!loading && !loadError && filtered.length === 0 && <p className="text-secondary">No hay productos que coincidan con la búsqueda.</p>}
    </section>

    <section className="mt-5">
      <h2>Pedidos</h2>
      {ordersError && <div className="alert alert-danger" role="alert">{ordersError} <button className="btn btn-sm btn-outline-danger ms-2" onClick={loadOrders}>Reintentar</button></div>}
      {ordersLoading && <Cargando mensaje="Cargando pedidos..." />}
      {!ordersLoading && !ordersError && orders.length === 0 && <p className="text-secondary">Todavía no hay pedidos.</p>}
      {!ordersLoading && !ordersError && orders.length > 0 && <div className="table-responsive admin-table"><table className="table align-middle"><thead><tr><th>Pedido</th><th>Fecha</th><th>Cliente</th><th>Total</th><th>Estado</th></tr></thead><tbody>{orders.map((order) => <tr key={order.id}><td>#{order.id}</td><td>{new Date(order.fecha).toLocaleString("es-CL")}</td><td>{order.nombreContacto}<small className="d-block text-secondary">{order.emailCliente}</small></td><td>{money(order.total)}</td><td><select className="form-select" aria-label={`Estado del pedido ${order.id}`} value={order.estado} disabled={busyOrderId === order.id} onChange={(event) => updateOrderStatus(order.id, event.target.value)}>{estadosPedido.map((estado) => <option key={estado} value={estado}>{estado.replaceAll("_", " ")}</option>)}</select></td></tr>)}</tbody></table></div>}
    </section>
  </main>;
}

function Information() {
  return <main className="container py-5"><p className="eyebrow">TE AYUDAMOS</p><h1>Información para nuestros clientes</h1><p className="lead text-secondary">Una experiencia de compra simple para particulares, maestros y contratistas.</p><div className="row g-4 mt-2"><div className="col-md-6"><article className="info-card"><i className="bi bi-shop" /><h2>Visítanos</h2><p>Ferretería Los Maestros, ubicada en La Serena, Región de Coquimbo.</p><p className="small text-secondary">La dirección exacta y horarios deben ser confirmados por el negocio antes de publicar la tienda.</p></article></div><div className="col-md-6"><article className="info-card"><i className="bi bi-truck" /><h2>Despachos</h2><p>Selecciona despacho en el checkout e ingresa la dirección de obra. La cobertura y el costo deben confirmarse con la ferretería.</p></article></div><div className="col-md-6"><article className="info-card"><i className="bi bi-box-seam" /><h2>Stock y disponibilidad</h2><p>El stock y los precios se consultan en el backend al cargar el catálogo.</p></article></div><div className="col-md-6"><article className="info-card"><i className="bi bi-receipt" /><h2>Cuenta corriente</h2><p>Los contratistas pueden indicar que desean solicitar evaluación de cuenta corriente. La aprobación y el saldo requieren gestión del negocio.</p></article></div></div><div className="map-placeholder mt-4"><i className="bi bi-geo-alt-fill" /><h2>Ubicación de la ferretería</h2><p>La Serena, Región de Coquimbo</p><span>Mapa demostrativo pendiente de integrar con Leaflet o Google Maps.</span></div></main>;
}

function Footer() {
  return <footer className="site-footer"><div className="container footer-grid"><div><Link className="footer-brand" to="/">FERRETERÍA LOS MAESTROS</Link><p>Materiales de construcción, herramientas y ferretería general.</p><small>La Serena · Región de Coquimbo</small></div><div><strong>Explora</strong><Link to="/categorias">Catálogo</Link><Link to="/ofertas">Ofertas</Link><Link to="/informacion">Información</Link></div><div><strong>Compra</strong><Link to="/carrito">Carrito de compras</Link><Link to="/checkout">Finalizar pedido</Link><small>Precios en pesos chilenos (CLP)</small></div></div><div className="container footer-bottom">© {new Date().getFullYear()} Ferretería Los Maestros · Proyecto académico DSY1104</div></footer>;
}

function AccessScreen({ notice = "" }) {
  const [mode, setMode] = useState("login");
  const [form, setForm] = useState({ nombre: "", email: "", contrasena: "" });
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const { login, register } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const update = (event) => setForm({ ...form, [event.target.name]: event.target.value });

  const submit = async (event) => {
    event.preventDefault();
    setError("");
    setSubmitting(true);
    try {
      if (mode === "register") await register(form);
      else await login({ email: form.email, contrasena: form.contrasena });
      navigate(location.state?.from?.pathname || "/", { replace: true });
    } catch (requestError) {
      setError(mensajeError(requestError));
    } finally {
      setSubmitting(false);
    }
  };

  return <main className="access-page">
    <form className="access-card" onSubmit={submit}>
      <div className="access-logo"><i className="bi bi-tools" /></div>
      <p className="eyebrow text-center">FERRETERÍA LOS MAESTROS</p>
      <h1>{mode === "login" ? "Inicia sesión" : "Crear una cuenta"}</h1>
      <p className="text-secondary text-center mb-4">{mode === "login" ? "Inicia sesión para comprar y preparar pedidos." : "Crea tu cuenta de cliente."}</p>
      {notice && <div className="alert alert-warning" role="alert">{notice}</div>}
      {error && <div className="alert alert-danger" role="alert">{error}</div>}
      {mode === "register" && <>
        <label className="form-label" htmlFor="auth-name">Nombre completo</label>
        <input id="auth-name" className="form-control mb-3" name="nombre" value={form.nombre} onChange={update} required minLength="3" maxLength="120" autoComplete="name" />
      </>}
      <label className="form-label" htmlFor="auth-email">Correo electrónico</label>
      <input id="auth-email" className="form-control mb-3" type="email" name="email" value={form.email} onChange={update} required autoComplete="email" />
      <label className="form-label" htmlFor="auth-password">Contraseña</label>
      <input id="auth-password" className="form-control mb-3" type="password" name="contrasena" value={form.contrasena} onChange={update} required minLength={mode === "login" ? 1 : 8} autoComplete={mode === "login" ? "current-password" : "new-password"} />
      {mode === "register" && <p className="small text-secondary">El registro crea una cuenta de cliente.</p>}
      <button className="btn btn-primary btn-lg w-100 mt-2" type="submit" disabled={submitting}>{submitting ? "Conectando..." : mode === "login" ? "Entrar" : "Registrarme"}</button>
      <p className="text-center small mt-4 mb-0">{mode === "login" ? "¿No tienes cuenta?" : "¿Ya tienes cuenta?"}{" "}
        <button type="button" className="btn btn-link p-0" onClick={() => { setMode(mode === "login" ? "register" : "login"); setError(""); }}>{mode === "login" ? "Regístrate" : "Inicia sesión"}</button>
      </p>
    </form>
  </main>;
}

export default function App() {
  const [allProducts, setAllProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [catalogLoading, setCatalogLoading] = useState(true);
  const [catalogError, setCatalogError] = useState("");
  const [cart, setCart] = useState(() => getCart());
  const [toast, setToast] = useState("");
  const { user, loading: authLoading, notice: authNotice, logout } = useAuth();

  const loadCatalog = useCallback(async () => {
    setCatalogLoading(true);
    setCatalogError("");
    try {
      const [products, categoryList] = await Promise.all([api.products.list(), api.categories.list()]);
      setAllProducts(products.map(productoDesdeApi));
      setCategories(categoryList);
    } catch (error) {
      setCatalogError(mensajeError(error));
    } finally {
      setCatalogLoading(false);
    }
  }, []);

  useEffect(() => { loadCatalog(); }, [loadCatalog]);

  useEffect(() => {
    if (allProducts.length === 0) return;
    setCart((current) => {
      const refreshed = current.map((item) => {
        const latest = allProducts.find((product) => product.id === item.id || product.code === item.code);
        return latest ? { ...latest, quantity: item.quantity } : item;
      });
      saveCart(refreshed);
      return refreshed;
    });
  }, [allProducts]);

  const add = (product) => {
    if (Number(product.stock) <= 0) {
      setToast("Este producto no tiene stock disponible.");
      return;
    }
    const currentCart = getCart();
    const updatedCart = addToCart(currentCart, product);
    saveCart(updatedCart);
    setCart(updatedCart);
    const added = updatedCart.find((item) => item.id === product.id);
    const existing = currentCart.find((item) => item.id === product.id);
    setToast(existing && added?.quantity === existing.quantity
      ? `Ya alcanzaste el stock disponible de ${product.name}.`
      : `${product.name} agregado al carrito.`);
    window.setTimeout(() => setToast(""), 2200);
  };

  return <>
    <Header count={cart.reduce((total, item) => total + item.quantity, 0)} user={user} onLogout={logout} />
    <Routes>
      <Route path="/" element={<Home products={allProducts} categories={categories} loading={catalogLoading} error={catalogError} onRetry={loadCatalog} onAdd={add} />} />
      <Route path="/categorias" element={<Catalog products={allProducts} categories={categories} loading={catalogLoading} error={catalogError} onRetry={loadCatalog} onAdd={add} />} />
      <Route path="/ofertas" element={<Catalog products={allProducts} categories={categories} loading={catalogLoading} error={catalogError} onRetry={loadCatalog} onAdd={add} offersOnly />} />
      <Route path="/carrito" element={<Cart cart={cart} products={allProducts} setCart={setCart} />} />
      <Route path="/checkout" element={<RutaProtegida><Checkout cart={cart} user={user || {}} setCart={setCart} /></RutaProtegida>} />
      <Route path="/informacion" element={<Information />} />
      <Route path="/admin" element={<RutaProtegida rol="ADMIN"><Admin products={allProducts} categories={categories} loading={catalogLoading} loadError={catalogError} onRetry={loadCatalog} setProducts={setAllProducts} /></RutaProtegida>} />
      <Route path="/mis-pedidos" element={<RutaProtegida><MisPedidos /></RutaProtegida>} />
      <Route path="/403" element={<Pagina403 />} />
      <Route path="/login" element={authLoading
        ? <main className="container py-5">Validando sesión...</main>
        : user ? <Navigate to="/" replace />
          : <AccessScreen notice={authNotice} />} />
      <Route path="*" element={<main className="container py-5"><h1>Página no encontrada</h1><Link to="/">Volver al inicio</Link></main>} />
    </Routes>
    <Footer />
    {toast && <div className="toast-message" role="status"><i className="bi bi-check-circle-fill me-2" />{toast}</div>}
  </>;
}
