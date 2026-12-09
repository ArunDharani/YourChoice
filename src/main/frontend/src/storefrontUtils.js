export function effectivePrice(product) {
  return Number(product.specialPrice ?? product.price ?? 0)
}

export function cartCount(items) {
  return items.reduce((total, item) => total + Math.max(0, Number(item.quantity) || 0), 0)
}

export function cartSubtotal(items) {
  return items.reduce((total, item) => total + effectivePrice(item) * Math.max(0, Number(item.quantity) || 0), 0)
}

export function formatPrice(value, currency = 'USD') {
  return new Intl.NumberFormat('en-US', { style: 'currency', currency, maximumFractionDigits: 2 }).format(Number(value) || 0)
}