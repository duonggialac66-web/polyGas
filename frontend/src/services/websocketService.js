/**
 * WebSocket Service for Real-time Permission Updates
 *
 * Flow:
 * 1. Connect to WebSocket on login
 * 2. Subscribe to user's permission update topic
 * 3. When admin changes permissions → receive message
 * 4. Auto-reload permissions → menu updates
 *
 * Dùng `Client` của @stomp/stompjs (thay cho Stomp.over) để có sẵn cơ chế
 * auto-reconnect + heartbeat. Lưu ý: SockJS đảm bảo kết nối WebSocket,
 * còn khả năng tự kết nối lại do STOMP Client quản lý qua `reconnectDelay`.
 */

import SockJS from 'sockjs-client'
import { Client } from '@stomp/stompjs'
import { loadUserPermissions } from '../stores/auth.js'

const WS_ENDPOINT = 'http://localhost:8080/api/ws'

let stompClient = null

/**
 * Connect to WebSocket server
 */
export function connectWebSocket(userId) {
  if (!userId) {
    return
  }
  // Đã có client đang hoạt động → không tạo trùng
  if (stompClient && stompClient.active) {
    return
  }

  try {
    stompClient = new Client({
      webSocketFactory: () => new SockJS(WS_ENDPOINT),
      // Tự động kết nối lại sau 5s khi mất kết nối
      reconnectDelay: 5000,
      // Heartbeat giữ kết nối sống (ms)
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      // Tắt log debug của thư viện
      debug: () => {}
    })

    stompClient.onConnect = () => onConnected(userId)

    stompClient.onStompError = (frame) => {
      console.error('❌ STOMP broker error:', frame?.headers?.message || frame)
    }

    stompClient.onWebSocketError = (event) => {
      console.error('❌ WebSocket error:', event)
    }

    // Khi mất kết nối, stompjs sẽ tự reconnect theo reconnectDelay (không cần xử lý thủ công)

    stompClient.activate()
  } catch (error) {
    console.error('WebSocket connection error:', error)
  }
}

/**
 * Handle successful connection
 */
function onConnected(userId) {
  console.log('✅ WebSocket connected')

  // Subscribe to user-specific permission updates
  stompClient.subscribe(`/topic/permissions-updated/${userId}`, async (message) => {
    console.log('📢 Permission update received:', message.body)
    const data = safeParse(message.body)

    if (data && data.type === 'PERMISSIONS_UPDATED') {
      console.log('🔄 Reloading permissions...')
      await loadUserPermissions()
      console.log('✅ Permissions reloaded - menu will update automatically')
    }
  })

  // Subscribe to global permission updates (when admin updates role permissions)
  stompClient.subscribe('/topic/permissions-updated-all', async (message) => {
    console.log('📢 Global permission update received:', message.body)
    const data = safeParse(message.body)

    if (data && data.type === 'PERMISSIONS_UPDATED_ALL') {
      console.log('🔄 Reloading permissions (role updated)...')
      await loadUserPermissions()
      console.log('✅ Permissions reloaded - menu will update automatically')
    }
  })
}

function safeParse(body) {
  try {
    return JSON.parse(body)
  } catch {
    return null
  }
}

/**
 * Disconnect from WebSocket
 */
export function disconnectWebSocket() {
  if (stompClient) {
    stompClient.deactivate()
    stompClient = null
  }
}

/**
 * Check if WebSocket is connected
 */
export function isWebSocketConnected() {
  return Boolean(stompClient && stompClient.connected)
}
