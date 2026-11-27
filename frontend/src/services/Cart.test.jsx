import { fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { MemoryRouter } from "react-router-dom";
import { Cart } from "../App";

const martillo = {
  id: 1,
  code: "HM001",
  name: "Martillo",
  price: 5000,
  unit: "Unidad",
  stock: 3,
  quantity: 1,
};

describe("interfaz del carrito", () => {
  beforeEach(() => localStorage.clear());

  it("actualiza cantidades y persiste el carrito", () => {
    const setCart = vi.fn();
    render(
      <MemoryRouter>
        <Cart cart={[martillo]} products={[martillo]} setCart={setCart} />
      </MemoryRouter>
    );

    fireEvent.click(screen.getByRole("button", { name: "Sumar Martillo" }));

    expect(setCart).toHaveBeenCalledWith([{ ...martillo, quantity: 2 }]);
    expect(JSON.parse(localStorage.getItem("flm_cart_v1"))).toEqual([
      { ...martillo, quantity: 2 },
    ]);
  });

  it("elimina artículos y guarda el carrito vacío", () => {
    const setCart = vi.fn();
    render(
      <MemoryRouter>
        <Cart cart={[martillo]} products={[martillo]} setCart={setCart} />
      </MemoryRouter>
    );

    fireEvent.click(screen.getByRole("button", { name: "Eliminar" }));

    expect(setCart).toHaveBeenCalledWith([]);
    expect(JSON.parse(localStorage.getItem("flm_cart_v1"))).toEqual([]);
  });
});
