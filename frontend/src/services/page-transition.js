import { onShow, onUnload } from '@dcloudio/uni-app'
import { nextTick, onUnmounted, ref } from 'vue'

export function usePageTransition(duration = 420) {
  const entering = ref(false)
  let timer

  onShow(() => {
    entering.value = false
    clearTimeout(timer)
    nextTick(() => {
      entering.value = true
      timer = setTimeout(() => {
        entering.value = false
      }, duration)
    })
  })

  function clearTransition() {
    clearTimeout(timer)
  }

  onUnload(clearTransition)
  onUnmounted(clearTransition)

  return entering
}
