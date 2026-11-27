import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { AuthProvider, useAuth } from "./AuthContext";
import RutaProtegida from "./RutaProtegida";

function tokenDePrueba(rol = "CLIENTE") {
  const payload = btoa(JSON.stringify({
    sub: "cliente@example.com",
    rol,
    exp: Date.now() / 1000 + 300,
  }));
  return `header.${payload}.signature`;
}

function respuesta(status, body) {
  return {
    ok: status >= 200 && status < 300,
    status,
    text: async () => body === null ? "" : JSON.stringify(body),
  };
}

function PanelSesion() {
  const { user, loading, login, register, logout, notice } = useAuth();
  return <section>
    <p>{loading ? "cargando" : user ? `${user.role}:${user.name}` : "sin sesión"}</p>
    <p>{notice}</p>
    <button onClick={() => login({ email: "cliente@example.com", contrasena: "secreto" })}>Login</button>
    <button onClick={() => register({ nombre: "Cliente nuevo", email: "nuevo@example.com", contrasena: "secreto" })}>Register</button>
    <button onClick={logout}>Logout</button>
  </section>;
}

function Montaje({ initialPath = "/" }) {
  return <MemoryRouter initialEntries={[initialPath]}>
    <AuthProvider>
      <Routes>
        <Route path="/" element={<PanelSesion />} />
        <Route path="/admin" element={<RutaProtegida rol="ADMIN"><p>Panel ADMIN</p></RutaProtegida>} />
        <Route path="/mis-pedidos" element={<RutaProtegida><p>Pedidos autenticados</p></RutaProtegida>} />
        <Route path="/403" element={<p>Acceso denegado</p>} />
        <Route path="/login" element={<PanelSesion />} />
      </Routes>
    </AuthProvider>
  </MemoryRouter>;
}

describe("AuthContext y rutas protegidas", () => {
  beforeEach(() => {
    vi.stubGlobal("fetch", vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("persiste token y datos de sesión al iniciar sesión contra la API", async () => {
    fetch.mockResolvedValueOnce(respuesta(200, {
      token: tokenDePrueba(),
      nombre: "Cliente de prueba",
      email: "cliente@example.com",
      rol: "CLIENTE",
    }));
    render(<Montaje />);

    fireEvent.click(screen.getByRole("button", { name: "Login" }));

    expect(await screen.findByText("CLIENTE:Cliente de prueba")).toBeInTheDocument();
    expect(localStorage.getItem("flm_access_token")).toBeTruthy();
    expect(JSON.parse(localStorage.getItem("flm_session_v1"))).toEqual({
      nombre: "Cliente de prueba",
      email: "cliente@example.com",
      rol: "CLIENTE",
    });
  });

  it("registra una cuenta de cliente y logout limpia la sesión persistida", async () => {
    fetch.mockResolvedValueOnce(respuesta(201, {
      token: tokenDePrueba(),
      nombre: "Cliente nuevo",
      email: "nuevo@example.com",
      rol: "CLIENTE",
    }));
    render(<Montaje />);
    fireEvent.click(screen.getByRole("button", { name: "Register" }));

    expect(await screen.findByText("CLIENTE:Cliente nuevo")).toBeInTheDocument();
    expect(fetch).toHaveBeenCalledWith(
      expect.stringContaining("/auth/register"),
      expect.objectContaining({ method: "POST" })
    );

    fireEvent.click(screen.getByRole("button", { name: "Logout" }));
    expect(await screen.findByText("sin sesión")).toBeInTheDocument();
    expect(localStorage.getItem("flm_access_token")).toBeNull();
    expect(localStorage.getItem("flm_session_v1")).toBeNull();
  });

  it("rehidrata una sesión persistida solo después de validarla con el backend", async () => {
    localStorage.setItem("flm_access_token", tokenDePrueba("ADMIN"));
    localStorage.setItem("flm_session_v1", JSON.stringify({
      nombre: "Administradora",
      email: "cliente@example.com",
      rol: "CLIENTE",
    }));
    fetch.mockResolvedValueOnce(respuesta(200, []));

    render(<Montaje />);

    expect(await screen.findByText("ADMIN:Administradora")).toBeInTheDocument();
    expect(fetch).toHaveBeenCalledWith(
      expect.stringContaining("/pedidos"),
      expect.objectContaining({
        headers: expect.objectContaining({ Authorization: `Bearer ${localStorage.getItem("flm_access_token")}` }),
      })
    );
  });

  it("cierra sesión, redirige y avisa cuando la validación del token responde 401", async () => {
    localStorage.setItem("flm_access_token", tokenDePrueba());
    localStorage.setItem("flm_session_v1", JSON.stringify({
      nombre: "Cliente",
      email: "cliente@example.com",
      rol: "CLIENTE",
    }));
    fetch.mockResolvedValueOnce(respuesta(401, { mensaje: "Token expirado" }));

    render(<Montaje initialPath="/mis-pedidos" />);

    expect(await screen.findByText("Tu sesión expiró")).toBeInTheDocument();
    expect(localStorage.getItem("flm_access_token")).toBeNull();
    expect(localStorage.getItem("flm_session_v1")).toBeNull();
  });

  it("permite mis pedidos a clientes y envía a 403 si intentan abrir administración", async () => {
    localStorage.setItem("flm_access_token", tokenDePrueba());
    fetch.mockResolvedValueOnce(respuesta(200, []));
    const { unmount } = render(<Montaje initialPath="/admin" />);

    expect(await screen.findByText("Acceso denegado")).toBeInTheDocument();
    unmount();

    fetch.mockResolvedValueOnce(respuesta(200, []));
    render(<Montaje initialPath="/mis-pedidos" />);
    expect(await screen.findByText("Pedidos autenticados")).toBeInTheDocument();
  });

  it("permite la ruta de administración solo a una sesión ADMIN validada", async () => {
    localStorage.setItem("flm_access_token", tokenDePrueba("ADMIN"));
    fetch.mockResolvedValueOnce(respuesta(200, []));

    render(<Montaje initialPath="/admin" />);

    expect(await screen.findByText("Panel ADMIN")).toBeInTheDocument();
  });
});
