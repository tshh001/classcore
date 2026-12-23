<script setup>
import { onMounted, onUnmounted } from 'vue'
import { relaunch } from './services/router'

function handleSessionExpired() {
  relaunch('login')
}

onMounted(() => uni.$on('session-expired', handleSessionExpired))
onUnmounted(() => uni.$off('session-expired', handleSessionExpired))
</script>

<style>
page {
  min-height: 100%;
  background: var(--paper);
  color: var(--ink);
  font-family: var(--font-ui);
}

button::after {
  border: 0;
}
</style>
