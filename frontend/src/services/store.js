const CART_KEY = "flm_cart_v1";

function readCart() {
  try {
    const saved = JSON.parse(localStorage.getItem(CART_KEY) || "[]");
    if (!Array.isArray(saved)) return [];
    return saved.filter((item) => item && (item.code || item.id))
      .map((item) => ({
        ...item,
        quantity: Math.max(1, Number(item.quantity) || 1),
      }));
  } catch {
    return [];
  }
}

export function getCart() {
  return readCart();
}

export function saveCart(cart) {
  localStorage.setItem(CART_KEY, JSON.stringify(cart));
}

export function addToCart(cart, product) {
  const stock = Math.max(0, Number(product.stock) || 0);
  if (stock <= 0) return cart;

  const key = product.code || product.id;
  const existing = cart.find((item) => (item.code || item.id) === key);
  if (existing) {
    return cart.map((item) => (item.code || item.id) === key
      ? { ...product, ...item, price: Number(product.price) || 0, stock, quantity: Math.min(item.quantity + 1, stock) }
      : item);
  }
  return [...cart, { ...product, quantity: 1 }];
}

export function cartTotal(cart) {
  return cart.reduce((total, item) => total + (Number(item.price) || 0) * (Number(item.quantity) || 0), 0);
}

export function clearCart() {
  localStorage.removeItem(CART_KEY);
}
