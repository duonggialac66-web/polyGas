import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Phase 6B: Quản trị vai trò, danh mục quyền, gán/thu hồi vai trò
 * Backend: /api/v1/roles, /api/v1/permissions, /api/v1/users/{userId}/roles
 */
export const roleService = {
  /** GET /api/v1/permissions — Trả về mảng catalog [{ code, module, description }] */
  async getPermissions() {
    const res = await apiClient.get('/permissions')
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/roles */
  async getRoles() {
    const res = await apiClient.get('/roles')
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** POST /api/v1/roles { code, name, description, permissions } */
  async createRole(payload) {
    const res = await apiClient.post('/roles', payload)
    return unwrap(res)
  },

  /** PUT /api/v1/roles/{id} { code, name, description, permissions } */
  async updateRole(id, payload) {
    const res = await apiClient.put(`/roles/${id}`, payload)
    return unwrap(res)
  },

  /** DELETE /api/v1/roles/{id} — Xóa hoặc ngừng hoạt động vai trò tùy chỉnh */
  async deleteRole(id) {
    return await apiClient.delete(`/roles/${id}`)
  },

  /** POST /api/v1/users/{userId}/roles { roleId, validFrom, validTo, reason } */
  async assignRole(userId, payload) {
    const res = await apiClient.post(`/users/${userId}/roles`, payload)
    return unwrap(res)
  },

  /** DELETE /api/v1/users/{userId}/roles/{roleId} */
  async revokeRole(userId, roleId) {
    const res = await apiClient.delete(`/users/${userId}/roles/${roleId}`)
    return unwrap(res)
  }
}

export default roleService
