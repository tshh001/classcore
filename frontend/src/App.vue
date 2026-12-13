<script setup>
import { onHide, onShow } from '@dcloudio/uni-app'
import { onMounted, onUnmounted } from 'vue'
import { startHeartbeat, stopHeartbeat } from './services/session'

function handleSessionExpired() {
  stopHeartbeat()
  uni.reLaunch({ url: '/pages/login/index' })
}

onShow(() => {
  if (uni.getStorageSync('tokenValue')) startHeartbeat()
})

onHide(() => stopHeartbeat())
onMounted(() => uni.$on('session-expired', handleSessionExpired))
onUnmounted(() => uni.$off('session-expired', handleSessionExpired))
</script>

<style>
page {
  min-height: 100%;
  background: #f5f2eb;
  color: #242a27;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", sans-serif;
}

button::after {
  border: 0;
}
</style>
