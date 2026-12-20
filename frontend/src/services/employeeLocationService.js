import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/** Nhãn + màu trạng thái sẵn sàng của shipper */
export const AVAILABILITY_META = {
  ONLINE: {
    label: 'Sẵn sàng nhận đơn',
    short: 'Sẵn sàng',
    badge: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    dot: 'bg-emerald-500',
    pin: '#10b981',
    ring: 'ring-emerald-400'
  },
  BUSY: {
    label: 'Đang giao hàng',
    short: 'Đang giao',
    badge: 'bg-amber-50 text-amber-700 border-amber-200',
    dot: 'bg-amber-500',
    pin: '#f59e0b',
    ring: 'ring-amber-400'
  },
  OFFLINE: {
    label: 'Ngoại tuyến',
    short: 'Ngoại tuyến',
    badge: 'bg-slate-100 text-slate-600 border-slate-200',
    dot: 'bg-slate-400',
    pin: '#94a3b8',
    ring: 'ring-slate-300'
  }
}

export function availabilityMeta(status) {
  return AVAILABILITY_META[(status || '').toUpperCase()] || AVAILABILITY_META.OFFLINE
}

/** Toạ độ kho trung tâm TP.HCM — tâm bản đồ mặc định */
export const DEPOT_LOCATION = { lat: 10.7769, lng: 106.7009 }

/** Khoảng cách (km) giữa 2 toạ độ — dùng để sắp xếp shipper gần kho */
export function distanceKm(from, to) {
  if (!from || !to) return null
  const toRad = value => (value * Math.PI) / 180
  const earthRadius = 6371
  const dLat = toRad(to.lat - from.lat)
  const dLng = toRad(to.lng - from.lng)
  const a = Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(from.lat)) * Math.cos(toRad(to.lat)) * Math.sin(dLng / 2) ** 2
  return earthRadius * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
}

/**
 * Service định vị GPS shipper
 * Backend: POST /api/v1/employee/location · GET /api/v1/admin/locations/live
 */
export const employeeLocationService = {
  /** GET /admin/locations/live?status=ONLINE|BUSY|OFFLINE */
  async getLiveLocations(status) {
    const params = status ? { status } : {}
    const res = await apiClient.get('/admin/locations/live', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /employee/location/me — vị trí đã ghim của chính tài khoản đang đăng nhập */
  async getMyLocation() {
    const res = await apiClient.get('/employee/location/me')
    const data = unwrap(res)
    return data || null
  },

  /**
   * POST /employee/location — ghim vị trí GPS (mặc định ghim cho chính tài khoản đang đăng nhập,
   * chỉ ADMIN mới truyền employeeId của người khác).
   */
  async updateMyLocation({ latitude, longitude, availabilityStatus, activeOrdersCount, employeeId } = {}) {
    const payload = { latitude, longitude }
    if (availabilityStatus) payload.availabilityStatus = availabilityStatus
    if (activeOrdersCount !== undefined && activeOrdersCount !== null) payload.activeOrdersCount = activeOrdersCount
    if (employeeId) payload.employeeId = employeeId
    const res = await apiClient.post('/employee/location', payload)
    return unwrap(res)
  }
}

export default employeeLocationService
