/**
 * Nội dung cổng khách hàng dùng chung cho trang chủ (/shop) và màn hình ADMIN.
 * - STOREFRONT_FALLBACK: bản sao DEFAULTS phía backend, để trang chủ vẫn đủ nội dung
 *   khi API chưa sẵn sàng (mất mạng / backend restart).
 * - STOREFRONT_GROUPS: mô tả form cấu hình (nhóm → trường → khóa), admin chỉ cần render.
 */

export const STOREFRONT_FALLBACK = {
  'brand.name': 'PolyGas',
  'brand.tagline': 'Gas tận bếp',

  'hero.eyebrow': 'Cửa hàng gas khu phố · từ 2009',
  'hero.titleTop': 'Gas tận',
  'hero.titleBottom': 'bếp.',
  'hero.note': 'Bình chính hãng, tem kiểm định, giao trong 2 giờ nội thành.',
  'hero.image': '/storefront/hero.png',

  'safety.eyebrow': 'Quy trình an toàn',
  'safety.title': 'Không bình nào rời kho khi chưa qua ba bước.',
  'safety.image': '/storefront/safety.png',
  'safety.step1.title': 'Soap test tìm rò rỉ',
  'safety.step1.desc': 'Xịt nước xà phòng quanh van và thân bình, bọt không sủi mới cho xuất kho.',
  'safety.step2.title': 'Cân đủ ký',
  'safety.step2.desc': 'Cân điện tử từng bình, số ký ghi thẳng lên phiếu giao cho khách.',
  'safety.step3.title': 'Dán tem niêm phong',
  'safety.step3.desc': 'Dán tem kiểm định còn hạn, shipper gọi trước khi tới và thu vỏ tại chỗ.',

  'products.eyebrow': 'Mặt hàng',
  'products.title': 'Chọn bình gas.',
  'products.note': 'Giá lấy trực tiếp từ hệ thống kho, cập nhật trong ngày.',
  'products.image': '/storefront/cylinders.png',
  'products.featuredIds': '',

  'contact.eyebrow': 'Ghé cửa hàng',
  'contact.title': 'Ghé chơi, hoặc gọi là có.',
  'contact.address': 'Số 12 Trần Phú, Phường Lộc Thọ, TP. Nha Trang',
  'contact.hotline': '1900 6868',
  'contact.hours': '06:30 – 20:00 hằng ngày',
  'contact.note': 'Giao trong nội thành 2 giờ · Đổi vỏ tận nơi · Bình có tem kiểm định',
  'contact.mapsUrl': 'https://maps.google.com/?q=12+Tran+Phu+Nha+Trang',
  'contact.image': '/storefront/contact.png',

  'footer.note': 'PolyGas · Cửa hàng gas khu phố'
}

/** Ảnh mẫu trong frontend/public/storefront để admin chọn nhanh */
export const STOREFRONT_PRESET_IMAGES = [
  { label: 'Mặt tiền cửa hàng', value: '/storefront/hero.png' },
  { label: 'Khu nạp / kiểm định', value: '/storefront/safety.png' },
  { label: 'Dàn bình gas', value: '/storefront/cylinders.png' },
  { label: 'Quầy liên hệ', value: '/storefront/contact.png' }
]

/** Mô tả form cấu hình, chia theo đúng 4 đoạn của trang chủ */
export const STOREFRONT_GROUPS = [
  {
    id: 'brand',
    label: 'Thương hiệu',
    hint: 'Hiển thị ở header và chân trang.',
    fields: [
      { key: 'brand.name', label: 'Tên cửa hàng', type: 'text' },
      { key: 'brand.tagline', label: 'Khẩu hiệu', type: 'text' },
      { key: 'footer.note', label: 'Ghi chú chân trang', type: 'text' }
    ]
  },
  {
    id: 'hero',
    label: 'Đoạn 1 · Mặt tiền cửa hàng',
    hint: 'Ảnh đầu trang và câu chào khách.',
    fields: [
      { key: 'hero.image', label: 'Ảnh mặt tiền', type: 'image' },
      { key: 'hero.eyebrow', label: 'Nhãn nhỏ', type: 'text' },
      { key: 'hero.titleTop', label: 'Tiêu đề dòng 1', type: 'text' },
      { key: 'hero.titleBottom', label: 'Tiêu đề dòng 2', type: 'text' },
      { key: 'hero.note', label: 'Mô tả ngắn', type: 'textarea' }
    ]
  },
  {
    id: 'safety',
    label: 'Đoạn 2 · Quy trình an toàn',
    hint: 'Ảnh minh hoạ và ba bước kiểm định trước khi xuất kho.',
    fields: [
      { key: 'safety.image', label: 'Ảnh quy trình', type: 'image' },
      { key: 'safety.eyebrow', label: 'Nhãn nhỏ', type: 'text' },
      { key: 'safety.title', label: 'Tiêu đề', type: 'textarea' },
      { key: 'safety.step1.title', label: 'Bước 1 · tên', type: 'text' },
      { key: 'safety.step1.desc', label: 'Bước 1 · mô tả', type: 'textarea' },
      { key: 'safety.step2.title', label: 'Bước 2 · tên', type: 'text' },
      { key: 'safety.step2.desc', label: 'Bước 2 · mô tả', type: 'textarea' },
      { key: 'safety.step3.title', label: 'Bước 3 · tên', type: 'text' },
      { key: 'safety.step3.desc', label: 'Bước 3 · mô tả', type: 'textarea' }
    ]
  },
  {
    id: 'products',
    label: 'Đoạn 3 · Bình Gas Trưng Bày 3D & Mặt Hàng',
    hint: 'Chọn trực tiếp các sản phẩm thật từ Kho để đưa lên vòng xoay 3D tại /shop và sửa nội dung đoạn giới thiệu.',
    fields: [
      { key: 'products.featuredIds', label: 'Sản phẩm trưng bày trên vòng xoay 3D', type: 'featured-products' },
      { key: 'products.eyebrow', label: 'Nhãn nhỏ', type: 'text' },
      { key: 'products.title', label: 'Tiêu đề', type: 'text' },
      { key: 'products.note', label: 'Mô tả ngắn', type: 'textarea' }
    ]
  },
  {
    id: 'contact',
    label: 'Đoạn 4 · Liên hệ & địa chỉ',
    hint: 'Thông tin khách nhìn thấy trước khi gọi đặt gas.',
    fields: [
      { key: 'contact.image', label: 'Ảnh liên hệ', type: 'image' },
      { key: 'contact.eyebrow', label: 'Nhãn nhỏ', type: 'text' },
      { key: 'contact.title', label: 'Tiêu đề', type: 'text' },
      { key: 'contact.address', label: 'Địa chỉ', type: 'textarea' },
      { key: 'contact.hotline', label: 'Hotline', type: 'text' },
      { key: 'contact.hours', label: 'Giờ mở cửa', type: 'text' },
      { key: 'contact.note', label: 'Ghi chú giao hàng', type: 'textarea' },
      { key: 'contact.mapsUrl', label: 'Liên kết bản đồ', type: 'text' }
    ]
  }
]

/** Gộp nội dung API trả về lên bản dự phòng, bỏ giá trị rỗng */
export function mergeStorefrontContent(payload) {
  const content = { ...STOREFRONT_FALLBACK }
  if (!payload || typeof payload !== 'object') return content
  Object.keys(STOREFRONT_FALLBACK).forEach((key) => {
    const value = payload[key]
    if (typeof value === 'string' && value.trim()) content[key] = value
  })
  return content
}
