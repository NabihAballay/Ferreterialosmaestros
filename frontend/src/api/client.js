const API_URL = (import.meta.env.VITE_API_URL || "http://localhost:8080/api").replace(/\/+$/, "");
const TOKEN_KEY = "flm_access_token";

export class ApiError extends Error {
  constructor(message, status, details = []) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.details = details;
  }
}

export function getAccessToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function setAccessToken(token) {
  localStorage.setItem(TOKEN_KEY, token);
}

export function clearAccessToken() {
  localStorage.removeItem(TOKEN_KEY);
}

async function request(path, options = {}) {
  const headers = { Accept: "application/json", ...options.headers };
  const isAuthRequest = path.startsWith("/auth/");
  const token = isAuthRequest ? null : getAccessToken();
  if (token) headers.Authorization = `Bearer ${token}`;

  let body = options.body;
  if (body !== undefined && !(body instanceof FormData)) {
    headers["Content-Type"] = "application/json";
    body = JSON.stringify(body);
  }

  const response = await fetch(`${API_URL}${path}`, {
    ...options,
    headers,
    body,
  });
  const rawBody = response.status === 204 ? "" : await response.text();
  let data = null;
  if (rawBody) {
    try {
      data = JSON.parse(rawBody);
    } catch {
      data = { mensaje: rawBody };
    }
  }

  if (!response.ok) {
    if (response.status === 401 && !isAuthRequest) {
      clearAccessToken();
      window.dispatchEvent(new Event("flm:session-expired"));
    }
    throw new ApiError(
      data?.mensaje || data?.message || `Error HTTP ${response.status}`,
      response.status,
      data?.detalles || []
    );
  }
  return data;
}

const queryString = (params) => {
  const query = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value) query.set(key, value);
  });
  const serialized = query.toString();
  return serialized ? `?${serialized}` : "";
};

export const api = {
  auth: {
    login: (credentials) => request("/auth/login", { method: "POST", body: credentials }),
    register: (registration) => request("/auth/register", { method: "POST", body: registration }),
  },
  products: {
    list: (filters = {}) => request(`/productos${queryString(filters)}`),
    create: (product) => request("/productos", { method: "POST", body: product }),
    update: (id, product) => request(`/productos/${id}`, { method: "PUT", body: product }),
    delete: (id) => request(`/productos/${id}`, { method: "DELETE" }),
  },
  categories: {
    list: () => request("/categorias"),
  },
  orders: {
    create: (order) => request("/pedidos", { method: "POST", body: order }),
    list: () => request("/pedidos"),
    changeStatus: (id, estado) => request(`/pedidos/${id}/estado`, {
      method: "PATCH",
      body: { estado },
    }),
  },
};

export function userFromToken(token = getAccessToken()) {
  if (!token) return null;
  try {
    const payload = JSON.parse(atob(token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/")));
    if (!payload.sub || !payload.rol || payload.exp * 1000 <= Date.now()) {
      clearAccessToken();
      return null;
    }
    return {
      email: payload.sub,
      name: payload.sub,
      role: payload.rol.toLowerCase(),
    };
  } catch {
    clearAccessToken();
    return null;
  }
}
