import { beforeEach, describe, expect, it } from "vitest";
import { addToCart, cartTotal, getCart, saveCart } from "./store";

const hammer = { id: "HM001", name: "Martillo", price: 5000, stock: 3 };

describe("carrito de compras", () => {
  beforeEach(() => localStorage.clear());

  it("agrega un producto al carrito", () => {
    const cart = addToCart([], hammer);
    expect(cart).toHaveLength(1);
    expect(cart[0].quantity).toBe(1);
  });

  it("aumenta la cantidad sin superar el stock", () => {
    let cart = [];
    cart = addToCart(cart, hammer);
    cart = addToCart(cart, hammer);
    cart = addToCart(cart, hammer);
    cart = addToCart(cart, hammer);
    expect(cart[0].quantity).toBe(3);
  });

  it("elimina o limita cantidades según el stock y no pierde el precio", () => {
    const cart = addToCart([{ ...hammer, quantity: 1 }], hammer);
    expect(cart[0].quantity).toBe(2);
    expect(cart[0].price).toBe(5000);
  });

  it("calcula el total del carrito", () => {
    expect(cartTotal([{ ...hammer, quantity: 2 }])).toBe(10000);
  });

  it("persiste el carrito en localStorage", () => {
    const cart = [{ ...hammer, quantity: 2 }];
    saveCart(cart);
    expect(getCart()).toEqual(cart);
  });

  it("recupera el carrito guardado sin depender del catálogo local", () => {
    localStorage.setItem("flm_cart_v1", JSON.stringify([{ ...hammer, quantity: 2 }]));
    expect(getCart()[0]).toMatchObject({ id: "HM001", quantity: 2 });
  });
});
