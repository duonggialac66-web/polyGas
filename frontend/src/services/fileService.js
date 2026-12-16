import apiClient from './api'

/**
 * Service tải tệp lên máy chủ (biên lai chuyển khoản, ảnh minh chứng...)
 * Backend: POST /api/v1/files/upload (multipart: file, folder)
 */
export const fileService = {
  /**
   * Tải ảnh lên và trả về { url, filename }
   * @param {File|Blob} file tệp ảnh (từ input file hoặc canvas webcam)
   * @param {string} folder thư mục lưu: 'receipts' | 'products' | 'general'
   */
  async uploadImage(file, folder = 'receipts') {
    const formData = new FormData()
    const filename = file?.name || `receipt-${Date.now()}.jpg`
    formData.append('file', file, filename)
    formData.append('folder', folder)
    const res = await apiClient.post('/files/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    const data = res?.data !== undefined ? res.data : res
    if (!data?.url) {
      throw new Error('Máy chủ không trả về đường dẫn ảnh')
    }
    return data
  }
}

export default fileService
