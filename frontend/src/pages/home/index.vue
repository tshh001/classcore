<script setup>
import { onShow, onUnload } from '@dcloudio/uni-app'
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { api } from '../../services/api'
import { pageData, requireSession } from '../../services/format'
import { usePageTransition } from '../../services/page-transition'

const user = ref(uni.getStorageSync('currentUser') || {})
const pageEntering = usePageTransition()
const announcements = ref([])
const pendingCount = ref(0)
const connection = ref('正在连接')
const hour = new Date().getHours()
const greeting = computed(() => hour < 11 ? '早上好' : hour < 18 ? '下午好' : '晚上好')

async function load() {
  if (!requireSession()) return
  user.value = uni.getStorageSync('currentUser') || {}
  try {
    const [heartbeat, noticePage] = await Promise.all([
      api.get('/heartbeat?limit=5'),
      api.get('/announcements?pageNum=1&pageSize=3')
    ])
    pendingCount.value = (heartbeat.pendingNotifications || []).length
    announcements.value = pageData(noticePage)
    connection.value = '连接稳定'
  } catch {
    connection.value = '暂时离线'
  }
}

function onHeartbeat(result) {
  pendingCount.value = (result.pendingNotifications || []).length
  connection.value = '连接稳定'
}

onShow(load)
onMounted(() => uni.$on('heartbeat', onHeartbeat))
onUnmounted(() => uni.$off('heartbeat', onHeartbeat))

function go(page) {
  uni.switchTab({ url: `/pages/${page}/index` })
}

function openAdmin() {
  uni.navigateTo({ url: '/pages/admin/index' })
}
</script>

<template>
  <view :class="['app-shell', 'home-page', { 'page-entering': pageEntering }]">
    <view class="topline">
      <view><text class="eyebrow">YOUR LEARNING SPACE</text><text class="welcome">{{ greeting }}，{{ user.name || user.account || '同学' }}</text></view>
      <view class="avatar">{{ (user.name || user.account || '知').charAt(0) }}</view>
    </view>
    <view class="hero">
      <view class="orbit" />
      <text class="hero-kicker">今天也向前一点</text>
      <text class="hero-title">把好奇心，<text>变成能力。</text></text>
      <text class="hero-copy">课程与进度都在这里，慢慢来，持续就好。</text>
      <button class="hero-action" @tap="go('courses')">浏览课程 <text>↗</text></button>
      <text class="hero-index">01 <text>/ 03</text></text>
    </view>
    <view class="status-row">
      <view class="surface status-card"><view class="pulse" /><view><text class="status-value">{{ connection }}</text><text class="status-label">学习空间在线</text></view></view>
      <view class="surface status-card"><view class="notice-number">{{ pendingCount }}</view><view><text class="status-value">待查看</text><text class="status-label">条新通知</text></view></view>
    </view>

    <view class="section-head"><view><text class="eyebrow">WHAT'S NEW</text><text class="section-title">最近公告</text></view><text class="arrow">↗</text></view>
    <view v-if="announcements.length" class="stack">
      <view v-for="item in announcements" :key="item.id" class="surface announcement">
        <view class="announcement-mark" />
        <view class="announcement-body"><text class="announcement-title">{{ item.title }}</text><text class="announcement-copy">{{ item.content }}</text></view>
        <text v-if="item.pinned" class="pin">置顶</text>
      </view>
    </view>
    <view v-else class="surface empty-note"><text class="empty-title">暂时没有新公告</text><text class="muted">有重要消息时，它会出现在这里。</text></view>

    <view class="quick-grid">
      <view class="quick surface" @tap="go('quiz-list')"><text class="quick-index">01</text><text class="quick-title">测验与练习</text><text class="muted">把知识练熟</text></view>
      <view class="quick surface" @tap="go('notifications')"><text class="quick-index">02</text><text class="quick-title">消息中心</text><text class="muted">保持信息同步</text></view>
    </view>
    <view v-if="user.roles?.includes('admin')" class="admin-link surface" @tap="openAdmin"><text>进入管理工作台</text><text class="arrow">↗</text></view>
    <view class="footnote"><text>一堂课，一点进步。</text><text>知序 · CLASSCORE</text></view>
  </view>
</template>

<style lang="scss" scoped>
.home-page { padding-top: 44rpx; }
.topline, .section-head, .status-row, .quick-grid, .footnote { display: flex; justify-content: space-between; }
.topline { align-items: center; margin-bottom: 30rpx; }
.welcome { display: block; margin-top: 10rpx; color: var(--ink); font: 500 39rpx Georgia, serif; }
.avatar { display: flex; width: 74rpx; height: 74rpx; align-items: center; justify-content: center; border: 1rpx solid #ded9cc; border-radius: 50%; background: #ece5d7; color: #76533f; font: 30rpx Georgia, serif; }
.hero { position: relative; min-height: 340rpx; overflow: hidden; padding: 36rpx 32rpx; border-radius: 28rpx; background: var(--forest); color: #f8f3e8; }
.orbit { position: absolute; top: -110rpx; right: -80rpx; width: 380rpx; height: 380rpx; border: 1rpx solid rgba(224,207,165,.27); border-radius: 50%; }
.orbit::after { position: absolute; inset: 52rpx; border: 1rpx solid rgba(224,207,165,.15); border-radius: 50%; content: ""; }
.hero-kicker { position: relative; color: #c5c6ad; font-size: 21rpx; letter-spacing: 2rpx; }
.hero-title { position: relative; display: block; margin-top: 24rpx; font: 500 40rpx/1.5 Georgia, serif; }
.hero-title text { color: #dfab83; }
.hero-copy { position: relative; display: block; max-width: 480rpx; margin-top: 10rpx; color: #c6cec5; font-size: 21rpx; line-height: 1.65; }
.hero-action { position: relative; display: flex; width: 220rpx; height: 66rpx; align-items: center; justify-content: space-between; margin: 25rpx 0 0; padding: 0 18rpx; border-radius: 12rpx; background: #e8d8c3; color: var(--forest); font-size: 21rpx; font-weight: 600; }
.hero-index { position: absolute; right: 28rpx; bottom: 20rpx; color: #e8d8c3; font: 24rpx Georgia, serif; }
.hero-index text { color: #8d9a8d; font-size: 18rpx; }
.status-row { gap: 14rpx; margin: 20rpx 0 42rpx; }
.status-card { display: flex; flex: 1; min-height: 108rpx; align-items: center; padding: 16rpx; }
.pulse { width: 15rpx; height: 15rpx; margin: 0 16rpx 0 6rpx; border-radius: 50%; background: #708b63; box-shadow: 0 0 0 8rpx rgba(112,139,99,.14); }
.notice-number { display: flex; width: 48rpx; height: 48rpx; align-items: center; justify-content: center; margin-right: 15rpx; border-radius: 50%; background: #f0e2d5; color: #a65c3b; font: 26rpx Georgia, serif; }
.status-value, .status-label { display: block; }
.status-value { color: #343c36; font-size: 21rpx; font-weight: 600; }
.status-label { margin-top: 6rpx; color: #94968e; font-size: 18rpx; }
.section-head { align-items: flex-end; margin-bottom: 18rpx; }
.section-title { display: block; margin-top: 8rpx; color: var(--ink); font: 500 37rpx Georgia, serif; }
.arrow { color: var(--clay); font-size: 32rpx; }
.announcement { display: flex; align-items: flex-start; padding: 21rpx; }
.announcement-mark { width: 7rpx; height: 56rpx; flex: 0 0 7rpx; margin: 4rpx 16rpx 0 0; border-radius: 8rpx; background: var(--clay); }
.announcement-body { display: flex; min-width: 0; flex: 1; flex-direction: column; }
.announcement-title { color: #323a34; font-size: 23rpx; font-weight: 600; }
.announcement-copy { display: -webkit-box; overflow: hidden; margin-top: 8rpx; color: #858981; font-size: 19rpx; line-height: 1.55; -webkit-box-orient: vertical; -webkit-line-clamp: 2; }
.pin { color: var(--clay); font-size: 18rpx; }
.empty-note { display: flex; flex-direction: column; padding: 26rpx; font-size: 20rpx; }
.empty-title { margin-bottom: 9rpx; color: #444c46; font-size: 22rpx; }
.quick-grid { gap: 14rpx; margin-top: 28rpx; }
.quick { display: flex; min-height: 150rpx; flex: 1; flex-direction: column; padding: 20rpx; }
.quick-index { color: var(--clay); font: 20rpx Georgia, serif; }
.quick-title { margin: 12rpx 0 7rpx; color: var(--forest); font-size: 22rpx; font-weight: 600; }
.quick .muted { font-size: 18rpx; }
.admin-link { display: flex; justify-content: space-between; margin-top: 14rpx; padding: 20rpx; color: var(--forest); font-size: 21rpx; }
.footnote { margin-top: 34rpx; color: #a0a097; font-size: 17rpx; letter-spacing: 1rpx; }
@media screen and (min-width: 768px) { .home-page { max-width: 820px; } .hero { min-height: 300px; padding: 36px; } }
</style>
