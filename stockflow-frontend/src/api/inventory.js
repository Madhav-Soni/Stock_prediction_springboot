import { request } from './http';

const BASE = '/inventory-api';
const PRODUCTS_PATH = import.meta.env.VITE_INVENTORY_PRODUCTS_PATH;
const MOVEMENTS_PATH = import.meta.env.VITE_INVENTORY_MOVEMENTS_PATH;
const CREATE_PRODUCT_PATH = import.meta.env.VITE_INVENTORY_CREATE_PRODUCT_PATH;
const STOCK_MOVEMENT_PATH = import.meta.env.VITE_INVENTORY_STOCK_MOVEMENT_PATH;

function requiredPath(value, label) {
  if (!value || value.includes('replace-with-confirmed')) {
    throw new Error(`Inventory API contract is not configured yet: confirm the ${label} endpoint in Inventory Service Swagger, then set its VITE_* path in .env.local.`);
  }
  return value;
}

export const inventoryApi = {
  listProducts: (token) => request(BASE, requiredPath(PRODUCTS_PATH, 'product-list'), { token }),
  listMovements: (token, productId) => request(BASE, requiredPath(MOVEMENTS_PATH, 'movement-history').replace('{id}', encodeURIComponent(productId)), { token }),
  createProduct: (token, payload) => request(BASE, requiredPath(CREATE_PRODUCT_PATH, 'create-product'), { token, method: 'POST', body: payload }),
  recordMovement: (token, productId, payload) =>
  request(
    BASE,
    requiredPath(STOCK_MOVEMENT_PATH, 'stock-movement')
      .replace('{id}', encodeURIComponent(productId)),
    { token, method: 'POST', body: payload }
  )
};

export function normalizeProducts(payload) {
  const rows = Array.isArray(payload)
    ? payload
    : payload?.content || payload?.products || payload?.items || payload?.data || [];
  if (!Array.isArray(rows)) return [];
  return rows.map((item) => ({
    id: item.id ?? item.productId ?? item.sku ?? '—',
    name: item.name ?? item.productName ?? item.title ?? 'Unnamed product',
    sku: item.sku ?? item.code ?? item.id ?? '—',
    category: item.category ?? item.categoryName ?? 'Uncategorised',
    quantity: item.quantity ?? item.stockQuantity ?? item.currentStock ?? item.availableQuantity ?? null,
    reorderLevel: item.reorderLevel ?? item.lowStockThreshold ?? item.minimumStock ?? null,
    raw: item
  }));
}
