<script setup>
import { onShow } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { api } from '../services/api'
import { notifyError, requireSession } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'
import { usePageTransition } from '../services/page-transition'
import { navigateTarget } from '../services/router'

const pageEntering = usePageTransition()
const notificationPage = usePagedList()
const announcementPage = usePagedList()
const notifications = notificationPage.items
const announcements = announcementPage.items
const notificationHasMore = notificationPage.hasMore
const notificationLoading = notificationPage.loading
const notificationTotal = notificationPage.total
const announcementHasMore = announcementPage.hasMore
const announcementLoading = announcementPage.loading
const announcementTotal = announcementPage.total
const selectedTab = ref('notifications')
const unreadCount = ref(0)

onShow(load)

async function load() {
  if (!requireSession()) return
  try {
    const [, , heartbeat] = await Promise.all([
      loadNotifications(true),
      loadAnnouncements(true),
      api.get('/heartbeat?limit=1')
    ])
    unreadCount.value = Number(heartbeat.unreadCount || 0)
  } catch (error) { notifyError(error) }
}

function loadNotifications(reset = false) {
  return notificationPage.load((pageNum, pageSize) => api.get(pagedUrl('/notifications', pageNum, pageSize)), reset)
}

function loadAnnouncements(reset = false) {
  return announcementPage.load((pageNum, pageSize) => api.get(pagedUrl('/announcements', pageNum, pageSize)), reset)
}

async function markRead(item) {
  if (item.read) return
  try {
    await api.put(`/notifications/${encodeURIComponent(item.id)}/read`)
    item.read = true
  } catch (error) { notifyError(error) }
}

async function markAllRead() {
  try {
    await api.put('/notifications/read-all')
    notifications.value.forEach(item => { item.read = true })
    unreadCount.value = 0
  } catch (error) { notifyError(error) }
}

function follow(item) {
  if (!item.targetUrl) return
  try {
    navigateTarget(item.targetUrl)
  } catch {
    uni.showToast({ title: '该通知没有可打开的页面', icon: 'none' })
  }
}
</script>

<template>
  <WebPageShell>
  <view :class="['app-shell', 'notifications-page', { 'page-entering': pageEntering }]">
    <view class="eyebrow">STAY IN THE LOOP</view>
    <text class="display-title">重要的，不会错过。</text>
    <view class="tabs">
      <text :class="{ active: selectedTab === 'notifications' }" @tap="selectedTab = 'notifications'">我的消息</text>
      <text data-testid="notifications-tab-announcements" :class="{ active: selectedTab === 'announcements' }" @tap="selectedTab = 'announcements'">课程公告</text>
    </view>
    <template v-if="selectedTab === 'notifications'">
      <view class="row-between"><text>{{ unreadCount }} 条未读</text><button v-if="unreadCount" data-testid="notifications-mark-all-read" class="secondary-button" @tap="markAllRead">全部标为已读</button></view>
      <view v-for="item in notifications" :key="item.id" data-testid="notice-card" :class="['surface', 'notice-card', { unread: !item.read }]" @tap="markRead(item); follow(item)">
        <view class="notice-dot" />
        <view class="notice-copy"><text class="notice-title">{{ item.title }}</text><text class="notice-content">{{ item.content }}</text><text class="notice-date">{{ item.createdAt }}</text></view>
      </view>
      <view v-if="!notifications.length" class="surface empty">目前没有新消息。</view>
      <view class="pagination-control">
        <button v-if="notificationHasMore" class="secondary-button" :loading="notificationLoading" @tap="loadNotifications()">加载更多消息</button>
        <text v-else>已显示 {{ notifications.length }} / {{ notificationTotal }} 条</text>
      </view>
    </template>
    <template v-else>
      <view v-for="item in announcements" :key="item.id" class="surface announcement-card">
        <view class="row-between"><text class="announcement-type">{{ item.type || '公告' }}</text><text v-if="item.pinned" class="pin">置顶</text></view>
        <text class="announcement-title">{{ item.title }}</text>
        <text class="announcement-content">{{ item.content }}</text>
        <text class="notice-date">{{ item.startsAt || '' }}</text>
      </view>
      <view v-if="!announcements.length" class="surface empty">目前没有公告。</view>
      <view class="pagination-control">
        <button v-if="announcementHasMore" class="secondary-button" :loading="announcementLoading" @tap="loadAnnouncements()">加载更多公告</button>
        <text v-else>已显示 {{ announcements.length }} / {{ announcementTotal }} 条</text>
      </view>
    </template>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.notifications-page { padding-top: 42rpx; }
.tabs { display: flex; gap: 28rpx; margin: 20rpx 0; border-bottom: 1rpx solid #dce2e8; }
.tabs text { padding: 12rpx 2rpx; color: #93979b; font-size: 20rpx; }
.tabs .active { border-bottom: 4rpx solid var(--secondary); color: var(--brand); font-weight: 600; }
.notice-card { display: flex; align-items: flex-start; margin-bottom: 12rpx; padding: 18rpx; }
.notice-card.unread { background: #fcfdfd; }
.notice-dot { width: 12rpx; height: 12rpx; flex: 0 0 12rpx; margin: 9rpx 14rpx 0 2rpx; border-radius: 50%; background: transparent; }
.unread .notice-dot { background: var(--secondary); }
.notice-copy { display: flex; min-width: 0; flex: 1; flex-direction: column; }
.notice-title, .announcement-title { color: #393e43; font-size: 22rpx; font-weight: 600; }
.notice-content, .announcement-content { margin-top: 8rpx; color: #7a7e82; font-size: 19rpx; line-height: 1.55; }
.notice-date { margin-top: 10rpx; color: #989c9f; font-size: 16rpx; }
.announcement-card { display: flex; flex-direction: column; margin-bottom: 12rpx; padding: 19rpx; }
.announcement-type { color: var(--secondary); font-size: 17rpx; }
.pin { color: var(--secondary); font-size: 17rpx; }
.announcement-title { margin-top: 12rpx; }
.empty { padding: 35rpx; color: #8d9195; text-align: center; }
</style>
