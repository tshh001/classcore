import { api, clearSession } from './api'

let heartbeatTimer = null

export function startHeartbeat() {
  stopHeartbeat()
  heartbeat()
  heartbeatTimer = setInterval(heartbeat, 60000)
}

export function stopHeartbeat() {
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer)
    heartbeatTimer = null
  }
}

async function heartbeat() {
  if (!uni.getStorageSync('tokenValue')) return
  try {
    const result = await api.get('/heartbeat?limit=5')
    uni.$emit('heartbeat', result)
  } catch (error) {
    if (error.message.includes('登录已过期')) {
      stopHeartbeat()
      clearSession()
    }
  }
}
