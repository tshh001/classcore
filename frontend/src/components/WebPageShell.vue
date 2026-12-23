<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { hasPermission } from '../services/format'
import { navigate } from '../services/router'

defineProps({
  guest: {
    type: Boolean,
    default: false
  }
})

const user = ref(uni.getStorageSync('currentUser') || {})
const currentPage = ref('')

const navigationItems = [
  { route: 'home', section: 'home', label: '学习概览' },
  { route: 'courses', section: 'courses', label: '课程空间', permission: 'menu.courses' },
  { route: 'notifications', section: 'notifications', label: '消息中心', permission: 'menu.notifications' },
  { route: 'profile', section: 'profile', label: '我的空间' },
  { route: 'admin', section: 'admin', label: '管理工作台', adminOnly: true }
]

function refresh() {
  user.value = uni.getStorageSync('currentUser') || {}
  const pages = getCurrentPages()
  currentPage.value = pages[pages.length - 1]?.route || ''
}

function isVisible(item) {
  const roles = Array.isArray(user.value.roles) ? user.value.roles : []
  if (item.adminOnly) return roles.includes('admin')
  if (item.permission) return hasPermission(item.permission)
  return true
}

function activeSection() {
  if (currentPage.value.startsWith('pages/admin')) return 'admin'
  if (currentPage.value === 'pages/home') return 'home'
  if (currentPage.value === 'pages/notifications') return 'notifications'
  if (currentPage.value === 'pages/profile') return 'profile'
  return 'courses'
}

function open(route) {
  navigate(route)
}

onMounted(() => {
  refresh()
  uni.$on('current-user-updated', refresh)
})
onBeforeUnmount(() => uni.$off('current-user-updated', refresh))
</script>

<template>
  <!-- #ifdef H5 -->
  <view :class="['web-shell', { 'is-guest': guest }]">
    <view v-if="guest" class="web-guest-panel">
      <view class="web-brand">
        <view class="web-brand-mark"><view /><view /><view /></view>
        <text>知序</text>
      </view>
      <text class="web-guest-kicker">课程 · 练习 · 成长</text>
      <text class="web-guest-title">让学习的每一步，<br />都有清晰回响。</text>
      <text class="web-guest-copy">从课堂到练习，把进步留在看得见的地方。</text>
      <view class="web-guest-note"><view class="guest-note-line" /><text>一个空间，连接教学与学习。</text></view>
    </view>
    <view v-else class="web-sidebar">
      <view class="web-brand">
        <view class="web-brand-mark"><view /><view /><view /></view>
        <view class="web-brand-copy"><text>知序</text><small>CLASSCORE</small></view>
      </view>
      <text class="web-sidebar-caption">学习与教学工作台</text>
      <view class="web-nav">
        <view
          v-for="item in navigationItems.filter(isVisible)"
          :key="item.route"
          :class="['web-nav-item', { active: activeSection() === item.section }]"
          tabindex="0"
          role="button"
          @tap="open(item.route)"
          @keydown.enter="open(item.route)"
          @keydown.space.prevent="open(item.route)"
        >
          <text>{{ item.label }}</text>
        </view>
      </view>
      <view class="web-sidebar-footer">
        <text class="web-online-dot" />
        <text>{{ user.name || user.account || '本地学习空间' }}</text>
      </view>
    </view>
    <view class="web-main">
      <view v-if="!guest" class="web-topbar">
        <text>课程学习空间</text>
        <text class="web-user-label">{{ user.name || user.account || '用户' }}</text>
      </view>
      <view class="web-page-content"><slot /></view>
    </view>
  </view>
  <!-- #endif -->
  <!-- #ifndef H5 -->
  <slot />
  <!-- #endif -->
</template>

<style lang="scss">
/* #ifdef H5 */
.web-shell {
  min-height: 100vh;
  background: var(--paper);
  color: var(--ink);
}

.web-main {
  min-width: 0;
  width: 100%;
}

.web-sidebar,
.web-topbar,
.web-guest-panel {
  display: none;
}

.web-page-content {
  min-width: 0;
}

@media (min-width: 1024px) {
  .web-sidebar {
    position: fixed;
    z-index: 20;
    top: 0;
    bottom: 0;
    left: 0;
    display: flex;
    width: 248px;
    flex-direction: column;
    padding: 28px 18px 22px;
    box-sizing: border-box;
    border-right: 1px solid var(--line);
    background: #ffffff;
  }

  .web-brand {
    display: flex;
    align-items: center;
    gap: 12px;
    color: var(--ink);
    font-size: 22px;
    font-weight: 700;
    letter-spacing: .5px;
  }

  .web-brand-mark {
    display: grid;
    width: 34px;
    height: 34px;
    grid-template-columns: repeat(2, 1fr);
    gap: 3px;
    padding: 6px;
    box-sizing: border-box;
    border-radius: 10px;
    background: var(--blue);
  }

  .web-brand-mark view {
    border-radius: 3px;
    background: var(--forest);
  }

  .web-brand-mark view:last-child {
    grid-column: 1 / span 2;
    background: #73b89b;
  }

  .web-brand-copy {
    display: flex;
    flex-direction: column;
    line-height: 1.1;
  }

  .web-brand-copy small {
    margin-top: 5px;
    color: #91a0b0;
    font-size: 9px;
    letter-spacing: 2px;
  }

  .web-sidebar-caption {
    margin: 42px 0 14px 8px;
    color: #8b9aac;
    font-size: 12px;
  }

  .web-nav {
    display: grid;
    gap: 5px;
  }

  .web-nav-item {
    display: flex;
    min-height: 46px;
    align-items: center;
    gap: 10px;
    padding: 0 13px;
    border-radius: 10px;
    border-left: 3px solid transparent;
    color: #64758a;
    cursor: pointer;
    font-size: 14px;
    transition: background .16s ease, color .16s ease, border-color .16s ease;
  }

  .web-nav-item:hover,
  .web-nav-item.active {
    border-left-color: var(--forest);
    background: var(--blue);
    color: var(--forest);
  }

  .web-nav-item:focus-visible {
    outline: 3px solid rgba(65, 105, 201, .3);
    outline-offset: 2px;
  }

  .web-sidebar-footer {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: auto;
    padding: 14px 8px 0;
    border-top: 1px solid var(--line);
    color: #718196;
    font-size: 12px;
  }

  .web-online-dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background: #57a887;
  }

  .web-topbar {
    position: sticky;
    z-index: 10;
    top: 0;
    display: flex;
    height: 64px;
    align-items: center;
    justify-content: space-between;
    padding: 0 42px;
    border-bottom: 1px solid var(--line);
    background: rgba(247, 250, 252, .96);
    color: #8190a2;
    font-size: 13px;
    backdrop-filter: blur(12px);
  }

  .web-topbar-divider {
    margin: 0 8px;
    color: #b6c7d7;
  }

  .web-user-label {
    color: var(--ink);
    font-size: 14px;
    font-weight: 600;
  }

  .web-main {
    width: calc(100% - 248px);
    min-height: 100vh;
    margin-left: 248px;
  }

  .web-page-content {
    padding: 24px 36px 40px;
  }

  .web-shell .web-main .web-page-content :deep(.app-shell) {
    width: 100%;
    max-width: 1000px;
    min-height: calc(100vh - 130px);
    margin-right: auto;
    margin-left: auto;
    padding: 22px 0 42px;
  }

  :deep(.custom-tab-bar) {
    display: none !important;
  }

  .web-shell.is-guest {
    display: grid;
    grid-template-columns: minmax(390px, .92fr) minmax(500px, 1.08fr);
    background: var(--paper);
  }

  .web-shell.is-guest .web-guest-panel {
    display: flex;
    min-height: 100vh;
    flex-direction: column;
    justify-content: center;
    padding: 70px clamp(36px, 7vw, 110px);
    box-sizing: border-box;
    background:
      linear-gradient(rgba(65, 105, 201, .045) 1px, transparent 1px),
      linear-gradient(90deg, rgba(65, 105, 201, .045) 1px, transparent 1px),
      radial-gradient(ellipse at 88% 18%, rgba(115, 184, 155, .18), transparent 33%),
      linear-gradient(145deg, #edf5fb 0%, #f4f9fc 70%, #eaf5f2 100%);
    background-size: 32px 32px, 32px 32px, auto, auto;
  }

  .web-shell.is-guest .web-guest-kicker {
    margin-top: 74px;
    color: #4169c9;
    font-size: 14px;
    font-weight: 700;
  }

  .web-shell.is-guest .web-guest-title {
    margin-top: 22px;
    color: var(--ink);
    font-family: var(--font-ui);
    font-size: clamp(38px, 4vw, 58px);
    font-weight: 700;
    line-height: 1.35;
  }

  .web-shell.is-guest .web-guest-copy {
    margin-top: 20px;
    color: #64758a;
    font-size: 15px;
  }

  .web-shell.is-guest .web-guest-note {
    display: flex;
    align-items: center;
    gap: 15px;
    margin-top: 100px;
    color: #64758a;
    font-size: 13px;
  }

  .guest-note-line {
    width: 32px;
    height: 2px;
    background: #73b89b;
  }

  .web-shell.is-guest .web-main {
    display: flex;
    width: auto;
    min-height: 100vh;
    align-items: center;
    justify-content: center;
    margin: 0;
    padding: 56px;
    box-sizing: border-box;
  }

  .web-shell.is-guest .web-page-content {
    width: 100%;
    max-width: 760px;
    padding: 0;
  }

  .web-shell.is-guest .web-page-content :deep(.login-shell) {
    min-height: auto;
    padding: 0;
    background: none;
  }

  .web-shell.is-guest .web-page-content :deep(.brand),
  .web-shell.is-guest .web-page-content :deep(.hero-copy),
  .web-shell.is-guest .web-page-content :deep(.login-footer) {
    display: none;
  }

  .web-shell.is-guest .web-page-content :deep(.login-card) {
    margin: 0;
  }
}
/* #endif */
</style>
