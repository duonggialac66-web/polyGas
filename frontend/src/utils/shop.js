/**
 * Tiện ích dùng chung cho cổng khách hàng (storefront)
 * - Định dạng tiền / ngày theo chuẩn Việt Nam
 * - Chuẩn hoá đường dẫn ảnh sản phẩm (ảnh tĩnh trong public/uploads từ backend)
 * - Quản lý giỏ hàng trong localStorage
 */

const CART_KEY = 'polygas_cart'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1'
const API_ORIGIN = API_BASE_URL.replace(/\/api\/v1\/?$/, '')

export const FALLBACK_IMAGE =
  'data:image/svg+xml;charset=UTF-8,' +
  encodeURIComponent(
    `<svg xmlns="http://www.w3.org/2000/svg" width="360" height="360" viewBox="0 0 360 360">
      <rect width="360" height="360" fill="#eff6ff"/>
      <g fill="none" stroke="#93c5fd" stroke-width="6" stroke-linecap="round">
        <rect x="130" y="110" width="100" height="150" rx="24"/>
        <path d="M165 110v-18h30v18"/>
        <path d="M180 150v70"/>
      </g>
    </svg>`
  )

/**
 * Bản dự phòng cho cổng khách hàng (nền blush): khung kem + nét hồng,
 * tránh khối trắng chói khi ảnh sản phẩm lỗi trong theme "tiệm kem phố".
 */
export const FALLBACK_IMAGE_DARK =
  'data:image/svg+xml;charset=UTF-8,' +
  encodeURIComponent(
    `<svg xmlns="http://www.w3.org/2000/svg" width="360" height="360" viewBox="0 0 360 360">
      <rect width="360" height="360" fill="#f3f5f8"/>
      <g fill="none" stroke="#c2410c" stroke-opacity="0.65" stroke-width="6" stroke-linecap="square">
        <rect x="130" y="110" width="100" height="150" rx="8"/>
        <path d="M165 110v-18h30v18"/>
        <path d="M180 150v70"/>
      </g>
    </svg>`
  )

/**
 * Ảnh trả về từ API có 3 dạng: URL tuyệt đối, /uploads/... (backend), /products/... (frontend public)
 */
export function resolveImageUrl(url) {
  if (!url || typeof url !== 'string') return FALLBACK_IMAGE
  const trimmed = url.trim()
  if (!trimmed) return FALLBACK_IMAGE
  if (/^https?:\/\//i.test(trimmed) || trimmed.startsWith('data:')) return trimmed
  if (trimmed.startsWith('/uploads')) return API_ORIGIN + trimmed
  return trimmed
}

export function formatCurrency(value) {
  const number = Number(value) || 0
  return number.toLocaleString('vi-VN') + ' ₫'
}

export function formatDateTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  return date.toLocaleString('vi-VN', {
    hour: '2-digit',
    minute: '2-digit',
    day: '2-digit',
    month: '2-digit',
    year: 'numeric'
  })
}

export function formatDate(value) {
  if (!value) return '—'
  const date = typeof value === 'string' && value.length === 10 ? value : new Date(value).toISOString().slice(0, 10)
  const [y, m, d] = date.split('-')
  return `${d}/${m}/${y}`
}

/**
 * Nhãn + tông màu cho từng trạng thái đơn đặt gas
 */
export const ORDER_STATUS_META = {
  QUOTE_REQUESTED: { label: 'Chờ cập nhật giá', classes: 'bg-amber-50 text-amber-700 ring-amber-200' },
  QUOTED: { label: 'Đã báo giá', classes: 'bg-violet-50 text-violet-700 ring-violet-200' },
  PENDING: { label: 'Chờ phân công', classes: 'bg-sky-50 text-sky-700 ring-sky-200' },
  ASSIGNED: { label: 'Đã phân công', classes: 'bg-indigo-50 text-indigo-700 ring-indigo-200' },
  DELIVERING: { label: 'Đang giao', classes: 'bg-blue-50 text-blue-700 ring-blue-200' },
  COMPLETED: { label: 'Hoàn thành', classes: 'bg-emerald-50 text-emerald-700 ring-emerald-200' },
  REJECTED: { label: 'Đã từ chối', classes: 'bg-rose-50 text-rose-700 ring-rose-200' },
  CANCELLED: { label: 'Đã hủy', classes: 'bg-rose-50 text-rose-700 ring-rose-200' }
}

export function statusMeta(status) {
  return ORDER_STATUS_META[status] || { label: status || '—', classes: 'bg-slate-100 text-slate-600 ring-slate-200' }
}

// ===== GIỎ HÀNG =====
export function readCart() {
  try {
    const raw = localStorage.getItem(CART_KEY)
    const parsed = raw ? JSON.parse(raw) : []
    return Array.isArray(parsed) ? parsed : []
  } catch (error) {
    return []
  }
}

export function writeCart(items) {
  localStorage.setItem(CART_KEY, JSON.stringify(items || []))
  window.dispatchEvent(new CustomEvent('polygas-cart-changed'))
}

export function addToCart(product, quantity = 1) {
  const items = readCart()
  const existing = items.find((item) => item.inventoryId === product.inventoryId)
  if (existing) {
    existing.quantity = Math.min(existing.quantity + quantity, product.availableFullQuantity || 500)
  } else {
    items.push({
      inventoryId: product.inventoryId,
      containerType: product.containerType,
      imageUrl: product.imageUrl || null,
      quantity,
      maxQuantity: product.availableFullQuantity || 500
    })
  }
  writeCart(items)
  return items
}

export function updateCartQuantity(inventoryId, quantity) {
  const items = readCart().map((item) =>
    item.inventoryId === inventoryId
      ? { ...item, quantity: Math.max(1, Math.min(quantity, item.maxQuantity || 500)) }
      : item
  )
  writeCart(items)
  return items
}

export function removeFromCart(inventoryId) {
  const items = readCart().filter((item) => item.inventoryId !== inventoryId)
  writeCart(items)
  return items
}

export function clearCart() {
  writeCart([])
}

export function cartSummary(items) {
  const list = items || readCart()
  const totalQuantity = list.reduce((sum, item) => sum + (Number(item.quantity) || 0), 0)
  return { totalQuantity }
}
