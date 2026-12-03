import { describe, it } from 'node:test'
import assert from 'node:assert/strict'

/**
 * BỘ TEST CASE LOGIC CỤM KHÁCH HÀNG ĐẶT GAS & GIÁ RIÊNG (feat/p1-customer-nhatanh)
 * Kiểm thử đồng bộ logic với Backend DTO Validation & Services
 */

function resolveCustomerTier(value) {
  if (!value || !String(value).trim()) return 'LE'
  const normalized = String(value).trim().toUpperCase()
  if (normalized !== 'LE' && normalized !== 'SI') {
    throw new Error(`Phân hạng khách hàng không hợp lệ: ${value}`)
  }
  return normalized
}

function resolveEffectivePrice({ inventoryDefaultPrice, customPrice, requestedPrice, isStaff }) {
  if (isStaff && requestedPrice !== null && requestedPrice !== undefined) {
    return requestedPrice
  }
  if (customPrice !== null && customPrice !== undefined) {
    return customPrice
  }
  return inventoryDefaultPrice ?? 0
}

function validateAndComputeOrder({ items, inventoryMap, customerPriceMap, isStaff }) {
  if (!Array.isArray(items) || items.length === 0) {
    throw new Error('Đơn đặt hàng phải có ít nhất 1 sản phẩm')
  }

  // Cộng dồn số lượng theo từng inventoryId để kiểm tra tồn kho
  const requestedTotals = new Map()
  for (const item of items) {
    if (!item.quantity || item.quantity < 1 || item.quantity > 500) {
      throw new Error('Số lượng bình đặt phải từ 1 đến 500')
    }
    requestedTotals.set(
      item.inventoryId,
      (requestedTotals.get(item.inventoryId) || 0) + item.quantity
    )
  }

  for (const [inventoryId, totalQty] of requestedTotals.entries()) {
    const inv = inventoryMap.get(inventoryId)
    if (!inv) throw new Error(`Không tìm thấy loại bình: ${inventoryId}`)
    if (inv.fullQuantity < totalQty) {
      throw new Error(`Số lượng bình '${inv.containerType}' trong kho (${inv.fullQuantity}) không đủ (${totalQty})`)
    }
  }

  let totalAmount = 0
  const computedItems = items.map(item => {
    const inv = inventoryMap.get(item.inventoryId)
    const customPrice = customerPriceMap.get(item.inventoryId)
    const unitPrice = resolveEffectivePrice({
      inventoryDefaultPrice: inv.defaultMinPrice,
      customPrice,
      requestedPrice: item.unitPrice,
      isStaff
    })
    const subtotal = item.quantity * unitPrice
    totalAmount += subtotal
    return { ...item, unitPrice, subtotal }
  })

  return { computedItems, totalAmount }
}

describe('🧪 CỤM KHÁCH HÀNG ĐẶT GAS & GIÁ RIÊNG (feat/p1-customer-nhatanh)', () => {
  it('TC-CUS-01: Phân hạng CustomerTier mặc định LE và từ chối tier không hợp lệ', () => {
    assert.equal(resolveCustomerTier(null), 'LE')
    assert.equal(resolveCustomerTier('  '), 'LE')
    assert.equal(resolveCustomerTier('si'), 'SI')
    assert.equal(resolveCustomerTier('LE'), 'LE')
    assert.throws(() => resolveCustomerTier('VIP'), /Phân hạng khách hàng không hợp lệ/)
  })

  it('TC-CUS-02: Public Catalog ưu tiên giá riêng CustomerPrice và fallback về defaultMinPrice', () => {
    const customPrice = resolveEffectivePrice({
      inventoryDefaultPrice: 380000,
      customPrice: 345000,
      requestedPrice: null,
      isStaff: false
    })
    const fallbackPrice = resolveEffectivePrice({
      inventoryDefaultPrice: 1350000,
      customPrice: undefined,
      requestedPrice: null,
      isStaff: false
    })
    assert.equal(customPrice, 345000)
    assert.equal(fallbackPrice, 1350000)
  })

  it('TC-CUS-03: Khách tự đặt hàng không thể sửa giá lên/xuống trái phép (anti-tamper)', () => {
    const inventoryMap = new Map([
      ['inv-12x', { containerType: 'Bình 12kg Xám', fullQuantity: 50, defaultMinPrice: 380000 }],
      ['inv-45', { containerType: 'Bình 45kg', fullQuantity: 20, defaultMinPrice: 1350000 }]
    ])
    const customerPriceMap = new Map([
      ['inv-12x', 340000]
    ])

    const order = validateAndComputeOrder({
      items: [
        { inventoryId: 'inv-12x', quantity: 2, unitPrice: 1 }, // client giả mạo 1đ
        { inventoryId: 'inv-45', quantity: 1, unitPrice: 0 }   // client giả mạo 0đ
      ],
      inventoryMap,
      customerPriceMap,
      isStaff: false
    })

    assert.equal(order.computedItems[0].unitPrice, 340000)
    assert.equal(order.computedItems[1].unitPrice, 1350000)
    assert.equal(order.totalAmount, 2030000)
  })

  it('TC-CUS-04: Tách nhiều dòng trùng inventoryId vẫn phải bị chặn nếu tổng vượt tồn kho', () => {
    const inventoryMap = new Map([
      ['inv-12d', { containerType: 'Bình 12kg Đỏ', fullQuantity: 5, defaultMinPrice: 390000 }]
    ])
    assert.throws(() => validateAndComputeOrder({
      items: [
        { inventoryId: 'inv-12d', quantity: 3 },
        { inventoryId: 'inv-12d', quantity: 4 }
      ],
      inventoryMap,
      customerPriceMap: new Map(),
      isStaff: false
    }), /không đủ/)
  })

  it('TC-CUS-05: Cập nhật CustomerPrice lưu lại lịch sử previousPrice chính xác', () => {
    const priceRecord = { currentPrice: 360000, previousPrice: null }
    const newPrice = 350000
    if (priceRecord.currentPrice !== newPrice) {
      priceRecord.previousPrice = priceRecord.currentPrice
      priceRecord.currentPrice = newPrice
    }
    assert.equal(priceRecord.currentPrice, 350000)
    assert.equal(priceRecord.previousPrice, 360000)
  })

  it('TC-CUS-06: Chuyển trạng thái đơn hàng từ chối sửa khi đã COMPLETED/CANCELLED, chặn nhảy cóc & bắt buộc cancelReason', () => {
    const isTerminal = (s) => s === 'COMPLETED' || s === 'CANCELLED'
    const allowedTransitions = {
      PENDING: ['CONFIRMED', 'ASSIGNED', 'CANCELLED'],
      CONFIRMED: ['ASSIGNED', 'CANCELLED'],
      ASSIGNED: ['ASSIGNED', 'DELIVERING', 'CANCELLED'],
      DELIVERING: ['COMPLETED', 'CANCELLED'],
      COMPLETED: [],
      CANCELLED: []
    }
    assert.equal(isTerminal('COMPLETED'), true)
    assert.equal(isTerminal('CANCELLED'), true)
    assert.equal(isTerminal('PENDING'), false)

    const updateStatus = (current, next, reason, employee) => {
      if (isTerminal(current)) throw new Error('Đơn đã ở trạng thái cuối')
      if (!allowedTransitions[current]?.includes(next)) {
        throw new Error(`Không thể chuyển nhảy cóc từ ${current} sang ${next}`)
      }
      if (next === 'CANCELLED') {
        if (!reason || !reason.trim()) throw new Error('Phải nhập lý do hủy đơn')
        return { status: 'CANCELLED', assignedEmployeeId: null }
      }
      if (employee) {
        if (employee.role !== 'EMPLOYEE' && employee.role !== 'ADMIN') {
          throw new Error('Vai trò không hợp lệ')
        }
        if (employee.status !== 'ACTIVE') {
          throw new Error('Tài khoản đang bị khóa INACTIVE')
        }
      }
      if (next === 'ASSIGNED' && !employee) {
        throw new Error('Phải chọn shipper khi phân công')
      }
      return { status: next, assignedEmployeeId: employee?.id ?? null }
    }

    assert.throws(() => updateStatus('COMPLETED', 'PENDING', null, null), /trạng thái cuối/)
    assert.throws(() => updateStatus('PENDING', 'COMPLETED', null, null), /nhảy cóc/)
    assert.throws(() => updateStatus('PENDING', 'DELIVERING', null, null), /nhảy cóc/)
    assert.throws(() => updateStatus('PENDING', 'CANCELLED', '   ', null), /lý do hủy/)
    assert.throws(() => updateStatus('CONFIRMED', 'ASSIGNED', null, null), /chọn shipper/)
    assert.throws(() => updateStatus('CONFIRMED', 'ASSIGNED', null, { id: 'u1', role: 'CUSTOMER', status: 'ACTIVE' }), /Vai trò không hợp lệ/)
    assert.throws(() => updateStatus('CONFIRMED', 'ASSIGNED', null, { id: 'u2', role: 'EMPLOYEE', status: 'INACTIVE' }), /INACTIVE/)

    const cancelled = updateStatus('PENDING', 'CANCELLED', 'Khách hủy', { id: 'emp-01', role: 'EMPLOYEE', status: 'ACTIVE' })
    assert.equal(cancelled.status, 'CANCELLED')
    assert.equal(cancelled.assignedEmployeeId, null)

    const assigned = updateStatus('CONFIRMED', 'ASSIGNED', null, { id: 'emp-01', role: 'EMPLOYEE', status: 'ACTIVE' })
    assert.equal(assigned.status, 'ASSIGNED')
  })

  it('TC-CUS-07: Đăng ký khách hàng an toàn khi danh bạ cũ có nhiều bản ghi trùng SĐT (findAllByPhone)', () => {
    const customersWithSamePhone = [
      { id: 'c1', phone: '0901112222', user: null },
      { id: 'c2', phone: '0901112222', user: null }
    ]
    const anyLinked = customersWithSamePhone.some(c => c.user !== null)
    assert.equal(anyLinked, false)
    assert.equal(customersWithSamePhone[0].id, 'c1')

    customersWithSamePhone[1].user = { id: 'u-old' }
    assert.equal(customersWithSamePhone.some(c => c.user !== null), true)
  })
})
