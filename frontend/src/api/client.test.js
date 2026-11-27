import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { api, clearAccessToken, getAccessToken, setAccessToken, userFromToken } from "./client";

describe("cliente HTTP central", () => {
  beforeEach(() => {
    localStorage.clear();
    vi.stubGlobal("fetch", vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("adjunta el token Bearer y serializa filtros de catálogo", async () => {
    setAccessToken("token-de-prueba");
    fetch.mockResolvedValue({ ok: true, status: 200, text: async () => "[]" });

    await api.products.list({ categoria: "Mat. Construcción", busqueda: "cemento" });

    expect(fetch).toHaveBeenCalledWith(
      expect.stringContaining("/productos?categoria=Mat.+Construcci%C3%B3n&busqueda=cemento"),
      expect.objectContaining({
        headers: expect.objectContaining({ Authorization: "Bearer token-de-prueba" }),
      })
    );
  });

  it("no envía un token anterior a los endpoints de autenticación", async () => {
    setAccessToken("token-anterior");
    fetch.mockResolvedValue({
      ok: true,
      status: 200,
      text: async () => JSON.stringify({
        token: "token-nuevo",
        nombre: "Cliente",
        email: "cliente@example.com",
        rol: "CLIENTE",
      }),
    });

    await api.auth.login({ email: "cliente@example.com", contrasena: "secreto" });

    expect(fetch.mock.calls[0][1].headers.Authorization).toBeUndefined();
  });

  it("expone errores del servidor y elimina el token tras un 401", async () => {
    setAccessToken("token-expirado");
    const evento = vi.fn();
    window.addEventListener("flm:session-expired", evento);
    fetch.mockResolvedValue({
      ok: false,
      status: 409,
      text: async () => JSON.stringify({ mensaje: "Stock insuficiente." }),
    });

    await expect(api.orders.create({ productos: [] })).rejects.toMatchObject({
      name: "ApiError",
      status: 409,
      message: "Stock insuficiente.",
    });

    fetch.mockResolvedValue({
      ok: false,
      status: 401,
      text: async () => JSON.stringify({ mensaje: "El token JWT ha expirado." }),
    });
    await expect(api.orders.list()).rejects.toMatchObject({ status: 401 });
    expect(getAccessToken()).toBeNull();
    expect(evento).toHaveBeenCalledOnce();
    window.removeEventListener("flm:session-expired", evento);
  });

  it("recupera el rol desde el token y limpia tokens inválidos", () => {
    const payload = btoa(JSON.stringify({ sub: "admin@example.com", rol: "ADMIN", exp: Date.now() / 1000 + 60 }));
    setAccessToken(`header.${payload}.signature`);

    expect(userFromToken()).toMatchObject({ email: "admin@example.com", role: "admin" });
    clearAccessToken();
    expect(userFromToken()).toBeNull();
    expect(getAccessToken()).toBeNull();
  });
});
