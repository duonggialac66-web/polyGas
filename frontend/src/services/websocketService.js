/**
 * WebSocket Service for Real-time Permission Updates
 * 
 * Flow:
 * 1. Connect to WebSocket on login
 * 2. Subscribe to user's permission update topic
 * 3. When admin changes permissions → receive message
 * 4. Auto-reload permissions → menu updates
 */

import SockJS from 'sockjs-client'
import { Stomp } from '@stomp/stompjs'
import { loadUserPermissions } from '../stores/auth.js'

let stompClient = null
let isConnected = false
let reconnectAttempts = 0
const MAX_RECONNECT_ATTEMPTS = 5

/**
 * Connect to WebSocket server
 */
export function connectWebSocket(userId) {
  if (isConnected || !userId) {
    return
  }

  try {
    const socket = new SockJS('http://localhost:8080/api/ws')
    stompClient = Stomp.over(socket)
    
    // Disable debug logs in production
    stompClient.debug = () => {}

    stompClient.connect(
      {},
      () => onConnected(userId),
      (error) => onError(error, userId)
    )
  } catch (error) {
    console.error('WebSocket connection error:', error)
  }
}

/**
 * Handle successful connection
 */
function onConnected(userId) {
  isConnected = true
  reconnectAttempts = 0
  console.log('✅ WebSocket connected')

  // Subscribe to user-specific permission updates
  stompClient.subscribe(`/topic/permissions-updated/${userId}`, async (message) => {
    console.log('📢 Permission update received:', message.body)
    const data = JSON.parse(message.body)
    
    if (data.type === 'PERMISSIONS_UPDATED') {
      console.log('🔄 Reloading permissions...')
      await loadUserPermissions()
      console.log('✅ Permissions reloaded - menu will update automatically')
    }
  })

  // Subscribe to global permission updates (when admin updates role permissions)
  stompClient.subscribe('/topic/permissions-updated-all', async (message) => {
    console.log('📢 Global permission update received:', message.body)
    const data = JSON.parse(message.body)
    
    if (data.type === 'PERMISSIONS_UPDATED_ALL') {
      console.log('🔄 Reloading permissions (role updated)...')
      await loadUserPermissions()
      console.log('✅ Permissions reloaded - menu will update automatically')
    }
  })
}

/**
 * Handle connection error
 */
function onError(error, userId) {
  isConnected = false
  console.error('❌ WebSocket error:', error)

  // Retry connection with exponential backoff
  if (reconnectAttempts < MAX_RECONNECT_ATTEMPTS) {
    reconnectAttempts++
    const delay = Math.min(1000 * Math.pow(2, reconnectAttempts), 30000)
    console.log(`🔄 Reconnecting in ${delay}ms (attempt ${reconnectAttempts}/${MAX_RECONNECT_ATTEMPTS})...`)
    
    setTimeout(() => {
      connectWebSocket(userId)
    }, delay)
  } else {
    console.warn('⚠️ Max reconnect attempts reached. WebSocket disabled.')
  }
}

/**
 * Disconnect from WebSocket
 */
export function disconnectWebSocket() {
  if (stompClient && isConnected) {
    stompClient.disconnect(() => {
      console.log('✅ WebSocket disconnected')
      isConnected = false
      reconnectAttempts = 0
    })
  }
}

/**
 * Check if WebSocket is connected
 */
export function isWebSocketConnected() {
  return isConnected
}
