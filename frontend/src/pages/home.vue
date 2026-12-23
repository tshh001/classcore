<script setup>
import { onShow } from '@dcloudio/uni-app'
import { computed, ref } from 'vue'
import { api } from '../services/api'
import { hasPermission, pageData, requireSession, storeCurrentUser } from '../services/format'
import { usePageTransition } from '../services/page-transition'
import { navigate } from '../services/router'

const user = ref(uni.getStorageSync('currentUser') || {})
const pageEntering = usePageTransition()
const announcements = ref([])
const pendingCount = ref(0)
const connection = ref('正在连接')
const hour = new Date().getHours()
const greeting = computed(() => hour < 11 ? '早上好' : hour < 18 ? '下午好' : '晚上好')
const isAdministrator = computed(() => (user.value.roles || []).includes('admin'))
const canAccessTeacherTools = computed(() =>
  (user.value.roles || []).includes('teacher')
    && !isAdministrator.value
    && hasPermission('menu.courses')
    && hasPermission('course.create')
)

async function load() {
  if (!requireSession()) return
  user.value = uni.getStorageSync('currentUser') || {}
  try {
    const identity = await api.get('/auth/me')
    user.value = { ...identity.user, permissions: identity.permissions || [] }
    storeCurrentUser(user.value)
    if (hasPermission('menu.notifications') && hasPermission('notification.read')) {
      const [heartbeat, noticePage] = await Promise.all([
        api.get('/heartbeat?limit=5'),
        api.get('/announcements?pageNum=1&pageSize=3')
      ])
      pendingCount.value = Number(heartbeat.unreadCount || 0)
      announcements.value = pageData(noticePage)
    } else {
      pendingCount.value = 0
      announcements.value = []
    }
    connection.value = '连接稳定'
  } catch {
    connection.value = '暂时离线'
  }
}

onShow(load)

function go(page) {
  navigate(page)
}

function openAdmin() {
  navigate('admin')
}
</script>

<template>
  <WebPageShell>
  <view :class="['app-shell', 'home-page', { 'page-entering': pageEntering }]">
    <view class="topline">
      <view class="welcome-copy"><text class="eyebrow">学习概览</text><text class="welcome">{{ greeting }}，{{ user.name || user.account || '同学' }}</text></view>
      <view class="avatar">{{ (user.name || user.account || '知').charAt(0) }}</view>
    </view>
    <view class="hero">
      <view class="hero-copy-block">
        <text class="hero-kicker">今天也向前一点</text>
        <text class="hero-title">把好奇心，变成能力。</text>
        <text class="hero-copy">课程、练习与成长，都在一个清晰的空间。</text>
        <button v-if="hasPermission('menu.courses') && hasPermission('course.read')" class="hero-action" @tap="go('courses')">
          <text>继续探索课程</text><text class="hero-arrow">↗</text>
        </button>
      </view>
      <view class="hero-illustration" aria-hidden="true">
        <view class="lesson-sheet lesson-sheet-back" />
        <view class="lesson-sheet lesson-sheet-front">
          <text class="sheet-heading">今日学习</text>
          <view class="sheet-row"><view class="sheet-mark course-mark" /><text>课程内容</text><view class="sheet-line" /></view>
          <view class="sheet-row"><view class="sheet-mark practice-mark" /><text>随堂练习</text><view class="sheet-line short-line" /></view>
          <view class="sheet-progress"><view /></view>
        </view>
      </view>
    </view>
    <view class="status-row">
      <view class="status-card status-connection"><view class="pulse" /><view><text class="status-label">学习空间</text><text class="status-value">{{ connection }}</text></view><text class="status-symbol">↗</text></view>
      <view v-if="hasPermission('menu.notifications') && hasPermission('notification.read')" class="status-card status-notice"><view class="notice-number">{{ pendingCount }}</view><view><text class="status-label">新的消息</text><text class="status-value">等你查看</text></view></view>
    </view>

    <template v-if="hasPermission('menu.notifications') && hasPermission('notification.read')">
      <view class="section-head"><view><text class="eyebrow">平台公告</text><text class="section-title">最近公告</text></view><text class="section-count">{{ announcements.length ? `0${announcements.length}` : '—' }}</text></view>
      <view v-if="announcements.length" class="stack">
        <view v-for="item in announcements" :key="item.id" class="surface announcement">
          <view class="announcement-mark" />
          <view class="announcement-body"><text class="announcement-title">{{ item.title }}</text><text class="announcement-copy">{{ item.content }}</text></view>
          <text v-if="item.pinned" class="pin">置顶</text>
        </view>
      </view>
      <view v-else class="surface empty-note"><text class="empty-title">暂时没有新公告</text><text class="muted">有重要消息时，它会出现在这里。</text></view>
    </template>

    <view class="quick-grid">
      <view v-if="hasPermission('menu.assessment') && hasPermission('assessment.read')" class="quick quick-practice" @tap="go('quizList')"><view class="quick-orbit">✳</view><text class="quick-index">练习空间</text><text class="quick-title">练习，让理解更扎实</text><text class="quick-link">去练习 <text>↗</text></text></view>
      <view v-if="hasPermission('menu.notifications') && hasPermission('notification.read')" class="quick quick-notices" @tap="go('notifications')"><view class="quick-orbit">✦</view><text class="quick-index">消息中心</text><text class="quick-title">重要消息，不会错过</text><text class="quick-link">看消息 <text>↗</text></text></view>
    </view>
    <view v-if="user.roles?.includes('admin')" class="admin-link surface" @tap="openAdmin"><text>进入管理工作台</text><text class="arrow">↗</text></view>
    <view v-if="canAccessTeacherTools" class="teacher-link surface" @tap="go('courses')"><text>教师工作台 · 创建和管理课程</text><text class="arrow">↗</text></view>
    <view class="footnote"><text>一堂课，一点进步。</text><text>知序 · CLASSCORE</text></view>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.home-page { padding-top: 44rpx; }
.topline, .section-head, .status-row, .quick-grid, .footnote { display: flex; justify-content: space-between; }
.topline { align-items: center; margin-bottom: 34rpx; }
.welcome-copy { display: flex; flex-direction: column; }
.welcome { display: block; margin-top: 11rpx; color: var(--ink); font-size: 38rpx; font-weight: 650; letter-spacing: -1rpx; }
.avatar { display: flex; width: 78rpx; height: 78rpx; align-items: center; justify-content: center; border: 4rpx solid #fff; border-radius: 50%; background: var(--mint); color: #317b67; font-size: 30rpx; font-weight: 650; box-shadow: 0 5rpx 14rpx rgba(54,81,110,.07); }
.hero { position: relative; display: flex; min-height: 340rpx; align-items: center; justify-content: space-between; gap: 20rpx; overflow: hidden; padding: 36rpx; border: 1rpx solid rgba(65,105,201,.12); border-radius: 24rpx; background: linear-gradient(118deg, #e2ebf5 0%, #edf2f7 72%, #e2eee9 100%); color: var(--ink); }
.hero-copy-block { position: relative; z-index: 1; min-width: 0; flex: 1; }
.hero-kicker { color: #52749b; font-size: 19rpx; font-weight: 600; }
.hero-title { display: block; max-width: 500rpx; margin-top: 24rpx; color: var(--ink); font-size: 43rpx; font-weight: 700; letter-spacing: -1rpx; line-height: 1.42; }
.hero-copy { display: block; max-width: 480rpx; margin-top: 12rpx; color: #61758a; font-size: 20rpx; line-height: 1.7; }
.hero-action { display: flex; width: 260rpx; height: 68rpx; align-items: center; justify-content: space-between; margin: 25rpx 0 0; padding: 0 20rpx; border-radius: 11rpx; background: var(--forest); color: #fff; font-size: 19rpx; font-weight: 600; }
.hero-arrow { font-size: 25rpx; }
.hero-illustration { position: relative; width: 282rpx; height: 224rpx; flex: 0 0 282rpx; }
.lesson-sheet { position: absolute; width: 228rpx; height: 190rpx; border: 1rpx solid rgba(65,105,201,.12); border-radius: 16rpx; }
.lesson-sheet-back { top: 10rpx; right: 8rpx; background: #d6eae2; transform: rotate(7deg); }
.lesson-sheet-front { top: 18rpx; left: 4rpx; display: flex; flex-direction: column; justify-content: center; padding: 19rpx; box-sizing: border-box; background: rgba(248,250,252,.94); box-shadow: 0 12rpx 30rpx rgba(54,81,110,.1); transform: rotate(-3deg); }
.sheet-heading { margin-bottom: 14rpx; color: var(--ink); font-size: 19rpx; font-weight: 700; }
.sheet-row { display: flex; align-items: center; gap: 8rpx; margin: 5rpx 0; color: #61758a; font-size: 14rpx; }
.sheet-mark { width: 10rpx; height: 10rpx; border-radius: 3rpx; }
.course-mark { background: #6790db; }
.practice-mark { background: #73b89b; }
.sheet-line { width: 48rpx; height: 5rpx; margin-left: auto; border-radius: 5rpx; background: #dce5ed; }
.short-line { width: 32rpx; }
.sheet-progress { height: 6rpx; margin-top: 12rpx; overflow: hidden; border-radius: 8rpx; background: #dce5ed; }
.sheet-progress view { width: 62%; height: 100%; border-radius: inherit; background: #73b89b; }
.status-row { align-items: stretch; gap: 12rpx; margin: 18rpx 0 40rpx; }
.status-card { position: relative; display: flex; min-height: 112rpx; flex: 1; align-items: center; padding: 16rpx; border-radius: 20rpx; }
.status-connection { background: var(--card); }
.status-notice { background: #e3e9ee; }
.pulse { width: 14rpx; height: 14rpx; margin: 0 16rpx 0 4rpx; border-radius: 50%; background: #57a887; box-shadow: 0 0 0 7rpx rgba(87,168,135,.12); }
.notice-number { display: flex; width: 52rpx; height: 52rpx; flex: 0 0 52rpx; align-items: center; justify-content: center; margin-right: 14rpx; border-radius: 50%; background: var(--sun); color: #8c6617; font-size: 24rpx; font-weight: 700; }
.status-value, .status-label { display: block; }
.status-value { color: var(--ink); font-size: 20rpx; font-weight: 650; }
.status-label { margin-bottom: 5rpx; color: var(--muted); font-size: 16rpx; }
.status-symbol { margin-left: auto; color: #91b4a1; font-size: 27rpx; }
.section-head { align-items: flex-end; margin-bottom: 16rpx; }
.section-title { display: block; margin-top: 8rpx; color: var(--ink); font-size: 30rpx; font-weight: 700; }
.section-count { color: #93a2b3; font-size: 20rpx; font-weight: 600; }
.announcement { display: flex; min-height: 100rpx; align-items: flex-start; padding: 20rpx; border-radius: 22rpx 22rpx 22rpx 7rpx; }
.announcement-mark { width: 6rpx; height: 60rpx; flex: 0 0 6rpx; margin: 4rpx 15rpx 0 0; border-radius: 8rpx; background: var(--forest); }
.announcement-body { display: flex; min-width: 0; flex: 1; flex-direction: column; }
.announcement-title { color: var(--ink); font-size: 22rpx; font-weight: 650; }
.announcement-copy { display: -webkit-box; overflow: hidden; margin-top: 8rpx; color: var(--muted); font-size: 18rpx; line-height: 1.6; -webkit-box-orient: vertical; -webkit-line-clamp: 2; }
.pin { color: #9a6d12; font-size: 18rpx; }
.empty-note { display: flex; flex-direction: column; padding: 26rpx; font-size: 19rpx; }
.empty-title { margin-bottom: 9rpx; color: var(--ink); font-size: 22rpx; }
.quick-grid { align-items: flex-start; gap: 12rpx; margin-top: 24rpx; }
.quick { position: relative; display: flex; min-height: 200rpx; overflow: hidden; flex: 1; flex-direction: column; justify-content: flex-end; padding: 20rpx; border-radius: 24rpx 24rpx 24rpx 7rpx; }
.quick-practice { min-height: 210rpx; flex: 1.12; }
.quick-notices { min-height: 174rpx; flex: .88; margin-top: 25rpx; }
.quick-practice { background: #e3eaf1; color: var(--ink); }
.quick-notices { border: 1rpx solid rgba(65,105,201,.16); background: #eaf0f5; color: var(--ink); }
.quick-orbit { position: absolute; top: 10rpx; right: 15rpx; color: rgba(65,105,201,.12); font-size: 78rpx; line-height: 1; }
.quick-notices .quick-orbit { top: auto; right: 18rpx; bottom: 76rpx; color: rgba(87,168,135,.18); font-size: 62rpx; }
.quick-index { color: #6a83a0; font-size: 14rpx; font-weight: 600; }
.quick-title { position: relative; max-width: 250rpx; margin: 10rpx 0 13rpx; color: var(--ink); font-size: 22rpx; font-weight: 650; line-height: 1.45; }
.quick-link { color: #4169c9; font-size: 17rpx; font-weight: 650; }
.quick-link text { padding-left: 5rpx; font-size: 21rpx; }
.admin-link { display: flex; justify-content: space-between; margin-top: 14rpx; padding: 20rpx; color: var(--forest); font-size: 21rpx; }
.teacher-link { display: flex; justify-content: space-between; margin-top: 14rpx; padding: 20rpx; color: var(--forest); font-size: 21rpx; }
.footnote { margin-top: 34rpx; color: #8999aa; font-size: 16rpx; }
@media screen and (min-width: 768px) { .home-page { max-width: 1000px; } .hero { min-height: 290px; padding: 36px; } }
@media screen and (max-width: 560px) {
  .hero { min-height: 310rpx; padding: 28rpx; }
  .hero-title { max-width: 430rpx; font-size: 39rpx; }
  .hero-illustration { width: 190rpx; flex-basis: 190rpx; transform: scale(.82); transform-origin: right center; }
}
@media screen and (max-width: 390px) {
  .hero-illustration { position: absolute; right: -20rpx; bottom: 10rpx; opacity: .26; }
  .hero-copy-block { max-width: 100%; }
}
</style>
