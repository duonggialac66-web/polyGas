/**
 * Composable for permission checking and translation
 * 
 * This composable provides utilities to:
 * - Check if current user has specific permissions
 * - Translate permission codes to Vietnamese
 * - Format permission displays
 */

import { computed, ref } from 'vue'
import { getRole } from '../stores/auth.js'
import { 
  translatePermission, 
  translateModule, 
  formatPermissionDisplay,
  groupPermissionsByModule 
} from '../utils/permissionTranslations.js'

// Store current user's permissions (fetched from backend)
const userPermissions = ref([])
// Cờ đánh dấu đã nạp xong danh sách quyền từ backend hay chưa.
// Khi chưa nạp xong, coi như chưa có quyền để tránh hiển thị nhầm toàn bộ menu.
const permissionsLoaded = ref(false)

/**
 * Set the current user's permissions
 * @param {string[]} permissions - Array of permission codes
 */
export function setUserPermissions(permissions) {
  userPermissions.value = permissions || []
  permissionsLoaded.value = true
}

/**
 * Đánh dấu chưa nạp quyền (dùng khi đăng xuất / đổi tài khoản)
 */
export function resetPermissions() {
  userPermissions.value = []
  permissionsLoaded.value = false
}

/**
 * Đã nạp xong danh sách quyền từ backend chưa
 */
export function arePermissionsLoaded() {
  return permissionsLoaded.value
}

/**
 * Get current user's permissions
 * @returns {string[]} Array of permission codes
 */
export function getUserPermissions() {
  return userPermissions.value
}

/**
 * Check if user has a specific permission
 * @param {string} permission - Permission code to check
 * @returns {boolean} True if user has the permission
 */
export function hasPermission(permission) {
  if (!permission) return false

  // Chưa nạp xong danh sách quyền từ backend → chưa có quyền nào.
  // Tránh hiển thị nhầm toàn bộ menu khi mảng quyền còn rỗng.
  if (!permissionsLoaded.value) return false

  // Quyết định hoàn toàn dựa trên danh sách quyền thật từ backend.
  // Vai trò legacy (User.role) không dùng để mở quyền — nhiều tài khoản
  // legacy là ADMIN nhưng vai trò RBAC chỉ có tập quyền hạn chế.
  const normalizedPermission = permission.replace(/^PERM_/, '')
  return userPermissions.value.some(p => {
    const normalized = p.replace(/^PERM_/, '')
    return normalized === normalizedPermission
  })
}

/**
 * Check if user has any of the specified permissions
 * @param {string[]} permissions - Array of permission codes
 * @returns {boolean} True if user has at least one permission
 */
export function hasAnyPermission(permissions) {
  if (!permissions || !permissions.length) return false
  return permissions.some(p => hasPermission(p))
}

/**
 * Check if user has all specified permissions
 * @param {string[]} permissions - Array of permission codes
 * @returns {boolean} True if user has all permissions
 */
export function hasAllPermissions(permissions) {
  if (!permissions || !permissions.length) return true
  return permissions.every(p => hasPermission(p))
}

/**
 * Composable hook for permission management
 */
export function usePermissions() {
  const currentRole = computed(() => getRole())
  const isAdmin = computed(() => {
    const role = currentRole.value
    return role === 'ADMIN' || role === 'ROLE_ADMIN' || role === 'OWNER' || role === 'ROLE_OWNER'
  })

  return {
    // State
    userPermissions: computed(() => userPermissions.value),
    currentRole,
    isAdmin,
    
    // Actions
    setUserPermissions,
    hasPermission,
    hasAnyPermission,
    hasAllPermissions,
    
    // Translation utilities
    translatePermission,
    translateModule,
    formatPermissionDisplay,
    groupPermissionsByModule
  }
}

export default usePermissions
