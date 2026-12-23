<script setup>
import { onShow } from '@dcloudio/uni-app'
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { routePath, navigate } from '../services/router'

const currentRoute = ref('')
const user = ref(uni.getStorageSync('currentUser') || {})
const tabs = computed(() => {
  const permissions = Array.isArray(user.value.permissions) ? user.value.permissions : []
  const admin = (user.value.roles || []).includes('admin')
  const allowed = code => admin || permissions.includes(code)
  return [
    { route: 'home', path: routePath('home').slice(1), label: '概览' },
    ...(allowed('menu.courses') && allowed('course.read') ? [{ route: 'courses', path: routePath('courses').slice(1), label: '课程' }] : []),
    ...(allowed('menu.notifications') && allowed('notification.read') ? [{ route: 'notifications', path: routePath('notifications').slice(1), label: '消息' }] : []),
    { route: 'profile', path: routePath('profile').slice(1), label: '我的' }
  ]
})

function refresh() {
  const pages = getCurrentPages()
  currentRoute.value = pages[pages.length - 1]?.route || ''
  user.value = uni.getStorageSync('currentUser') || {}
}

function openTab(route) {
  navigate(route)
}

onShow(refresh)
onMounted(() => {
  refresh()
  uni.$on('current-user-updated', refresh)
})
onBeforeUnmount(() => uni.$off('current-user-updated', refresh))
</script>

<template>
  <view class="custom-tab-bar">
    <view
      v-for="tab in tabs"
      :key="tab.path"
      :class="['tab-item', { active: currentRoute === tab.path }]"
      @tap="openTab(tab.route)"
    >
      {{ tab.label }}
    </view>
  </view>
</template>

<style lang="scss" scoped>
.custom-tab-bar {
  position: fixed;
  z-index: 1000;
  right: 0;
  bottom: 0;
  left: 0;
  display: flex;
  min-height: 100rpx;
  justify-content: space-around;
  padding: 18rpx 12rpx calc(18rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
  border-top: 1rpx solid var(--line);
  background: var(--blue);
}
.tab-item {
  min-width: 100rpx;
  padding: 12rpx 18rpx;
  color: var(--muted);
  font-size: 22rpx;
  text-align: center;
}
.tab-item.active { color: var(--forest); font-weight: 650; }
</style>
