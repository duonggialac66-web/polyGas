/**
 * v-permission directive
 * 
 * Hide/show elements based on user permissions
 * 
 * Usage:
 *   v-permission="'USER_CREATE'"          - Single permission
 *   v-permission="['USER_CREATE', 'USER_UPDATE']"  - Any of these permissions
 *   v-permission.all="['USER_CREATE', 'USER_UPDATE']"  - All permissions required
 * 
 * Examples:
 *   <button v-permission="'USER_CREATE'">Tạo người dùng</button>
 *   <div v-permission="['INVENTORY_VIEW', 'INVENTORY_UPDATE']">...</div>
 *   <div v-permission.all="['USER_CREATE', 'USER_UPDATE']">...</div>
 */

import { hasPermission, hasAnyPermission, hasAllPermissions } from '../composables/usePermissions.js'

function checkPermission(el, binding) {
  const { value, modifiers } = binding
  
  if (!value) {
    return true
  }
  
  let hasRequiredPermission = false
  
  if (Array.isArray(value)) {
    // Array of permissions
    if (modifiers.all) {
      // Require all permissions
      hasRequiredPermission = hasAllPermissions(value)
    } else {
      // Require any permission (default)
      hasRequiredPermission = hasAnyPermission(value)
    }
  } else {
    // Single permission string
    hasRequiredPermission = hasPermission(value)
  }
  
  return hasRequiredPermission
}

export default {
  mounted(el, binding) {
    const hasRequiredPermission = checkPermission(el, binding)
    
    if (!hasRequiredPermission) {
      // Remove element from DOM if no permission
      el.style.display = 'none'
      el.setAttribute('data-permission-hidden', 'true')
    }
  },
  
  updated(el, binding) {
    const hasRequiredPermission = checkPermission(el, binding)
    
    if (!hasRequiredPermission) {
      el.style.display = 'none'
      el.setAttribute('data-permission-hidden', 'true')
    } else {
      // Restore element if permission is granted
      if (el.getAttribute('data-permission-hidden')) {
        el.style.display = ''
        el.removeAttribute('data-permission-hidden')
      }
    }
  }
}
