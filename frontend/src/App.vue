<script setup>
import { onMounted, onUnmounted } from 'vue'

function handleSessionExpired() {
  uni.reLaunch({ url: '/pages/login/index' })
}

onMounted(() => uni.$on('session-expired', handleSessionExpired))
onUnmounted(() => uni.$off('session-expired', handleSessionExpired))
</script>

<style>
page {
  min-height: 100%;
  background: #f2f0e9;
  color: #303b36;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", sans-serif;
}

button::after {
  border: 0;
}
</style>
