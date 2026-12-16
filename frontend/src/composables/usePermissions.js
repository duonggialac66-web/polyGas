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

/**
 * Set the current user's permissions
 * @param {string[]} permissions - Array of permission codes
 */
export function setUserPermissions(permissions) {
  userPermissions.value = permissions || []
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
  
  // ADMIN and OWNER roles have all permissions
  const role = getRole()
  if (role === 'ADMIN' || role === 'ROLE_ADMIN' || role === 'OWNER' || role === 'ROLE_OWNER') {
    return true
  }
  
  // For regular users: check permissions
  // If permissions haven't loaded, allow temporarily to prevent blank screen
  // The router guard will handle actual access control
  if (userPermissions.value.length === 0) {
    // Check if we're still loading (initial state)
    // Allow access temporarily, will be validated by backend
    return true
  }
  
  // Check in user's permission list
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
