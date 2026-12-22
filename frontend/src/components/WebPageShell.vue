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
  { route: 'home', section: 'home', label: '学习概览', number: '01' },
  { route: 'courses', section: 'courses', label: '课程空间', number: '02', permission: 'menu.courses' },
  { route: 'notifications', section: 'notifications', label: '消息中心', number: '03', permission: 'menu.notifications' },
  { route: 'profile', section: 'profile', label: '我的空间', number: '04' },
  { route: 'admin', section: 'admin', label: '管理工作台', number: '05', adminOnly: true }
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
      <text class="web-guest-kicker">CLASSCORE · LEARNING SPACE</text>
      <text class="web-guest-title">把教学与学习，<br />放进同一处清晰空间。</text>
      <text class="web-guest-copy">课程、练习与成长，都在一个清晰的空间。</text>
      <view class="web-guest-note"><text>01</text><text>为每一次学习，留下清晰的轨迹。</text></view>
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
          @tap="open(item.route)"
        >
          <text class="web-nav-number">{{ item.number }}</text>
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
        <text>CLASSCORE <text class="web-topbar-divider">/</text> 教学管理平台</text>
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
  background: #f2f0e9;
  color: #303b36;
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
    width: 258px;
    flex-direction: column;
    padding: 34px 22px 24px;
    box-sizing: border-box;
    border-right: 1px solid rgba(48, 59, 54, .08);
    background: #fbfaf6;
  }

  .web-brand {
    display: flex;
    align-items: center;
    gap: 12px;
    color: #303b36;
    font-size: 24px;
    font-weight: 700;
    letter-spacing: 2px;
  }

  .web-brand-mark {
    display: grid;
    width: 36px;
    height: 36px;
    grid-template-columns: repeat(2, 1fr);
    gap: 3px;
    padding: 6px;
    box-sizing: border-box;
    border-radius: 11px;
    background: #e2e7dd;
    transform: rotate(-6deg);
  }

  .web-brand-mark view {
    border-radius: 2px;
    background: #4a5d51;
  }

  .web-brand-mark view:last-child {
    grid-column: 1 / span 2;
  }

  .web-brand-copy {
    display: flex;
    flex-direction: column;
    line-height: 1.1;
  }

  .web-brand-copy small {
    margin-top: 5px;
    color: #8d9189;
    font-size: 9px;
    letter-spacing: 2px;
  }

  .web-sidebar-caption {
    margin: 52px 0 16px 8px;
    color: #999b93;
    font-size: 12px;
    letter-spacing: 2px;
  }

  .web-nav {
    display: grid;
    gap: 7px;
  }

  .web-nav-item {
    display: flex;
    min-height: 48px;
    align-items: center;
    gap: 14px;
    padding: 0 12px;
    border-radius: 9px;
    color: #687168;
    cursor: pointer;
    font-size: 14px;
    transition: background .18s ease, color .18s ease;
  }

  .web-nav-item:hover,
  .web-nav-item.active {
    background: #e9ece5;
    color: #3e5548;
  }

  .web-nav-number {
    color: #a78d72;
    font-size: 10px;
    letter-spacing: 1px;
  }

  .web-sidebar-footer {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: auto;
    padding: 14px 8px 0;
    border-top: 1px solid rgba(48, 59, 54, .09);
    color: #777d74;
    font-size: 12px;
  }

  .web-online-dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background: #7d9a77;
  }

  .web-topbar {
    position: sticky;
    z-index: 10;
    top: 0;
    display: flex;
    height: 68px;
    align-items: center;
    justify-content: space-between;
    padding: 0 38px;
    border-bottom: 1px solid rgba(48, 59, 54, .08);
    background: rgba(242, 240, 233, .94);
    color: #83877e;
    font-size: 11px;
    letter-spacing: 1.5px;
    backdrop-filter: blur(12px);
  }

  .web-topbar-divider {
    margin: 0 8px;
    color: #b7a58f;
  }

  .web-user-label {
    color: #536258;
    font-size: 13px;
    letter-spacing: 0;
  }

  .web-main {
    width: calc(100% - 258px);
    min-height: 100vh;
    margin-left: 258px;
  }

  .web-page-content {
    padding: 18px 28px 36px;
  }

  .web-shell .web-main .web-page-content :deep(.app-shell) {
    width: 100%;
    max-width: 1000px;
    min-height: calc(100vh - 130px);
    margin-right: auto;
    margin-left: auto;
    padding: 20px 0 40px;
  }

  :deep(.custom-tab-bar) {
    display: none !important;
  }

  .web-shell.is-guest {
    display: grid;
    grid-template-columns: minmax(390px, .92fr) minmax(500px, 1.08fr);
    background: #f7f5ef;
  }

  .web-shell.is-guest .web-guest-panel {
    display: flex;
    min-height: 100vh;
    flex-direction: column;
    justify-content: center;
    padding: 70px clamp(36px, 7vw, 110px);
    box-sizing: border-box;
    background:
      radial-gradient(ellipse at 86% 16%, rgba(201, 111, 76, .2), transparent 34%),
      linear-gradient(145deg, #e6e9df 0%, #f0eee6 68%, #e8e4d9 100%);
  }

  .web-shell.is-guest .web-guest-kicker {
    margin-top: 74px;
    color: #9c705a;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 3px;
  }

  .web-shell.is-guest .web-guest-title {
    margin-top: 22px;
    color: #303b36;
    font-family: Georgia, "Times New Roman", serif;
    font-size: clamp(38px, 4vw, 58px);
    line-height: 1.35;
  }

  .web-shell.is-guest .web-guest-copy {
    margin-top: 20px;
    color: #72786f;
    font-size: 15px;
  }

  .web-shell.is-guest .web-guest-note {
    display: flex;
    align-items: center;
    gap: 15px;
    margin-top: 100px;
    color: #72786f;
    font-size: 13px;
  }

  .web-shell.is-guest .web-guest-note text:first-child {
    color: #9c705a;
    font-size: 11px;
    letter-spacing: 2px;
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
