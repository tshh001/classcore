<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { hasPermission } from '../services/format'
import { navigate, navigateBack } from '../services/router'

const props = defineProps({
  guest: {
    type: Boolean,
    default: false
  }
})

const user = ref(uni.getStorageSync('currentUser') || {})
const currentPage = ref('')
const tabPages = new Set([
  'pages/home',
  'pages/courses',
  'pages/notifications',
  'pages/profile'
])
const canShowNavigation = computed(() => !props.guest && currentPage.value !== 'pages/login' && currentPage.value !== 'pages/home')
const canShowBack = computed(() => canShowNavigation.value && !tabPages.has(currentPage.value))

const navigationItems = [
  { route: 'home', section: 'home', label: '学习概览', icon: 'overview' },
  { route: 'courses', section: 'courses', label: '课程空间', icon: 'courses', permission: 'menu.courses' },
  { route: 'notifications', section: 'notifications', label: '消息中心', icon: 'notifications', permission: 'menu.notifications' },
  { route: 'profile', section: 'profile', label: '我的空间', icon: 'profile' },
  { route: 'admin', section: 'admin', label: '管理工作台', icon: 'admin', adminOnly: true }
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

function goBack() {
  navigateBack()
}

function goHome() {
  navigate('home')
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
      <image class="web-brand-image" src="/static/zhixu-app-icon.png" mode="aspectFill" aria-hidden="true" />
        <text>知序</text>
      </view>
      <text class="web-guest-kicker">课程 · 练习 · 成长</text>
      <text class="web-guest-title">让学习的每一步，<br />都有清晰回响。</text>
      <text class="web-guest-copy">从课堂到练习，把进步留在看得见的地方。</text>
      <view class="web-guest-note"><view class="guest-note-line" /><text>一个空间，连接教学与学习。</text></view>
    </view>
    <view v-else class="web-sidebar">
      <view class="web-brand">
        <image class="web-brand-image" src="/static/zhixu-app-icon.png" mode="aspectFill" aria-hidden="true" />
        <view class="web-brand-copy"><text>知序</text><small>CLASSCORE</small></view>
      </view>
      <text class="web-sidebar-caption">学习与教学工作台</text>
      <view class="web-nav">
        <view
          v-for="item in navigationItems.filter(isVisible)"
          :key="item.route"
          :class="['web-nav-item', { active: activeSection() === item.section }]"
          :data-testid="`nav-${item.route}`"
          tabindex="0"
          role="button"
          @tap="open(item.route)"
          @keydown.enter="open(item.route)"
          @keydown.space.prevent="open(item.route)"
        >
          <view :class="['nav-icon', `nav-icon-${item.icon}`]" aria-hidden="true"><view /></view>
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
      <view class="web-page-content">
        <view v-if="canShowNavigation" class="page-actions">
          <button
            v-if="canShowBack"
            class="page-action"
            data-testid="navigation-back"
            role="button"
            tabindex="0"
            @tap="goBack"
            @keydown.enter.prevent="goBack"
            @keydown.space.prevent="goBack"
          >
            <text class="page-action-chevron" aria-hidden="true">‹</text>
            <text>返回上一级</text>
          </button>
          <button class="page-action home-action" data-testid="navigation-home" role="button" tabindex="0" @tap="goHome">
            <text class="home-action-mark" aria-hidden="true">⌂</text>
            <text>回到主界面</text>
          </button>
        </view>
        <slot />
      </view>
    </view>
  </view>
  <!-- #endif -->
  <!-- #ifndef H5 -->
  <view v-if="canShowNavigation" class="page-actions">
    <button v-if="canShowBack" class="page-action" data-testid="navigation-back" @tap="goBack">
      <text class="page-action-chevron" aria-hidden="true">‹</text>
      <text>返回上一级</text>
    </button>
    <button class="page-action home-action" data-testid="navigation-home" @tap="goHome">
      <text class="home-action-mark" aria-hidden="true">⌂</text>
      <text>回到主界面</text>
    </button>
  </view>
  <slot />
  <!-- #endif -->
</template>

<style lang="scss">
.page-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.page-action {
  display: inline-flex;
  min-height: 36px;
  align-items: center;
  justify-content: center;
  gap: 6px;
  margin: 0;
  padding: 0 12px;
  border: 1px solid var(--line, rgba(46, 67, 88, .12));
  border-radius: 8px;
  background: var(--card, #f8fafc);
  color: var(--brand, #5d7894);
  cursor: pointer;
  font: inherit;
  font-size: 13px;
  line-height: 1.2;
}

.page-action::after {
  border: 0;
}

.page-action-chevron,
.home-action-mark {
  font-size: 20px;
  line-height: 1;
}

.home-action {
  border-color: transparent;
  background: var(--blue, #e2eaf2);
  font-weight: 600;
}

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
    background: var(--card);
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

  .web-brand-image {
    display: block;
    width: 38px;
    height: 38px;
    flex: 0 0 38px;
    border: 1px solid var(--line);
    border-radius: 11px;
    background: var(--blue);
  }

  .web-brand-copy {
    display: flex;
    flex-direction: column;
    line-height: 1.1;
  }

  .web-brand-copy small {
    margin-top: 5px;
    color: #91a1b0;
    font-size: 9px;
    letter-spacing: 2px;
  }

  .web-sidebar-caption {
    margin: 42px 0 14px 8px;
    color: #8b9cac;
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
    gap: 12px;
    padding: 0 13px;
    border-radius: 10px;
    border-left: 3px solid transparent;
    color: #64788a;
    cursor: pointer;
    font-size: 14px;
    transition: background .16s ease, color .16s ease, border-color .16s ease;
  }

  .web-nav-item:hover,
  .web-nav-item.active {
    border-left-color: var(--brand);
    background: var(--blue);
    color: var(--brand);
  }

  .web-nav-item:focus-visible {
    outline: 3px solid rgba(106, 134, 160, .3);
    outline-offset: 2px;
  }

  .web-sidebar-footer {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: auto;
    padding: 14px 8px 0;
    border-top: 1px solid var(--line);
    color: #718496;
    font-size: 12px;
  }

  .web-online-dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background: #63819c;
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
    background: rgba(238, 241, 244, .96);
    color: #8192a2;
    font-size: 13px;
    backdrop-filter: blur(12px);
  }

  .web-topbar-divider {
    margin: 0 8px;
    color: #bac7d3;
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
      linear-gradient(rgba(106, 134, 160, .045) 1px, transparent 1px),
      linear-gradient(90deg, rgba(106, 134, 160, .045) 1px, transparent 1px),
      radial-gradient(ellipse at 88% 18%, rgba(126, 150, 173, .18), transparent 33%),
      linear-gradient(145deg, #e8edf1 0%, #eff2f5 70%, #e3e8ed 100%);
    background-size: 32px 32px, 32px 32px, auto, auto;
  }

  .web-shell.is-guest .web-guest-kicker {
    margin-top: 74px;
    color: #6a86a0;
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
    color: #64788a;
    font-size: 15px;
  }

  .web-shell.is-guest .web-guest-note {
    display: flex;
    align-items: center;
    gap: 15px;
    margin-top: 100px;
    color: #64788a;
    font-size: 13px;
  }

  .guest-note-line {
    width: 32px;
    height: 2px;
    background: #7e96ad;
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
