/**
 * WebSocket Service for Real-time Permission Updates & Hybrid Chat Support
 */

import SockJS from 'sockjs-client'
import { Client } from '@stomp/stompjs'
import { loadUserPermissions } from '../stores/auth.js'

const WS_ENDPOINT = 'http://localhost:8080/api/ws'

let stompClient = null
let activeUserId = null
let nextListenerId = 1

// Map<listenerId, { topic, handler, stompSub }>
const customListeners = new Map()

/**
 * Connect to WebSocket server
 */
export function connectWebSocket(userId) {
  if (!userId) {
    return
  }
  activeUserId = userId
  // Đã có client đang hoạt động → không tạo trùng
  if (stompClient && stompClient.active) {
    return
  }

  try {
    stompClient = new Client({
      webSocketFactory: () => new SockJS(WS_ENDPOINT),
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      debug: () => {}
    })

    stompClient.onConnect = () => onConnected(activeUserId)

    stompClient.onStompError = (frame) => {
      console.error('❌ STOMP broker error:', frame?.headers?.message || frame)
    }

    stompClient.onWebSocketError = (event) => {
      console.error('❌ WebSocket error:', event)
    }

    stompClient.activate()
  } catch (error) {
    console.error('WebSocket connection error:', error)
  }
}

function subscribeCustomListener(entry) {
  if (!stompClient || !stompClient.connected) return
  try {
    if (entry.stompSub) {
      entry.stompSub.unsubscribe()
    }
    entry.stompSub = stompClient.subscribe(entry.topic, (message) => {
      const data = safeParse(message.body)
      entry.handler(data, message)
    })
  } catch (err) {
    console.warn('Không thể subscribe topic:', entry.topic, err)
  }
}

/**
 * Handle successful connection
 */
function onConnected(userId) {
  console.log('✅ WebSocket connected')

  stompClient.subscribe(`/topic/permissions-updated/${userId}`, async (message) => {
    const data = safeParse(message.body)
    if (data && data.type === 'PERMISSIONS_UPDATED') {
      await loadUserPermissions()
    }
  })

  stompClient.subscribe('/topic/permissions-updated-all', async (message) => {
    const data = safeParse(message.body)
    if (data && data.type === 'PERMISSIONS_UPDATED_ALL') {
      await loadUserPermissions()
    }
  })

  customListeners.forEach((entry) => subscribeCustomListener(entry))
}

/**
 * Đăng ký lắng nghe một STOMP topic bất kỳ (tự khôi phục khi reconnect).
 * Trả về hàm hủy đăng ký.
 */
export function subscribeTopic(topic, handler, userIdFallback = null) {
  if (!topic || typeof handler !== 'function') {
    return () => {}
  }
  const id = nextListenerId++
  const entry = { topic, handler, stompSub: null }
  customListeners.set(id, entry)

  if (userIdFallback && (!stompClient || !stompClient.active)) {
    connectWebSocket(userIdFallback)
  }
  if (stompClient && stompClient.connected) {
    subscribeCustomListener(entry)
  }

  return () => {
    const target = customListeners.get(id)
    if (target?.stompSub) {
      try {
        target.stompSub.unsubscribe()
      } catch {
        // bỏ qua lỗi khi socket đã đóng
      }
    }
    customListeners.delete(id)
  }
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
  customListeners.forEach((entry) => {
    entry.stompSub = null
  })
  activeUserId = null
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
