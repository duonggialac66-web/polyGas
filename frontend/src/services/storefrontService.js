import { reactive } from 'vue'
import apiClient from './api'
import { mergeStorefrontContent } from '../utils/storefront'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Nội dung cổng khách hàng dùng chung (header, footer, trang chủ, màn ADMIN).
 * Chỉ gọi API một lần rồi chia sẻ cho mọi component qua `storefrontState`.
 */
export const storefrontState = reactive({
  data: mergeStorefrontContent(null),
  loaded: false
})

let pending = null

/** Tải nội dung; luôn có bản dự phòng nên không cần bắt lỗi ở nơi gọi */
export async function loadStorefrontContent(force = false) {
  if (storefrontState.loaded && !force) return storefrontState.data
  if (pending) return pending

  pending = apiClient
    .get('/public/storefront')
    .then((res) => {
      storefrontState.data = mergeStorefrontContent(unwrap(res))
      storefrontState.loaded = true
      return storefrontState.data
    })
    .catch((err) => {
      console.warn('Không tải được nội dung cổng khách hàng:', err?.message || err)
      return storefrontState.data
    })
    .finally(() => {
      pending = null
    })

  return pending
}

/**
 * Service cho màn hình ADMIN (yêu cầu role ADMIN do backend @PreAuthorize)
 * - PUT /api/v1/admin/storefront : lưu các khóa đã thay đổi
 */
export const storefrontService = {
  getContent: () => loadStorefrontContent(true),

  async updateContent(payload) {
    const data = unwrap(await apiClient.put('/admin/storefront', payload))
    storefrontState.data = mergeStorefrontContent(data)
    storefrontState.loaded = true
    return storefrontState.data
  },

  /** Tải ảnh cho cổng khách hàng — POST /api/v1/files/upload (multipart: file, folder=general) */
  async uploadImage(file) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('folder', 'general')
    const res = await apiClient.post('/files/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    const data = unwrap(res)
    if (!data?.url) {
      throw new Error('Máy chủ không trả về đường dẫn ảnh')
    }
    return data
  }
}

export default storefrontService
