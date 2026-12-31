<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { api } from '../services/api'
import { notifyError, requireSession } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'

const courseId = ref('')
const applicationPage = usePagedList()
const applications = applicationPage.items
const hasMore = applicationPage.hasMore
const loading = applicationPage.loading
const total = applicationPage.total

onLoad(options => { courseId.value = options.courseId || '' })
onShow(load)

async function load(reset = true) {
  if (!courseId.value || !requireSession()) return
  try {
    await applicationPage.load((pageNum, pageSize) => api.get(pagedUrl(
      `/courses/${encodeURIComponent(courseId.value)}/join-applications`,
      pageNum,
      pageSize,
      { status: 'PENDING' }
    )), reset)
  } catch (error) { notifyError(error) }
}

async function review(application, decision) {
  try {
    await api.post(`/courses/${encodeURIComponent(courseId.value)}/join-applications/${encodeURIComponent(application.id)}/review`, { status: decision })
    applications.value = applications.value.filter(item => item.id !== application.id)
    total.value = Math.max(0, total.value - 1)
    uni.showToast({ title: decision === 'APPROVE' ? '已批准加入' : '已拒绝申请', icon: 'success' })
  } catch (error) { notifyError(error) }
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell applications-page">
    <view class="eyebrow">MEMBERSHIP REQUESTS</view>
    <text class="display-title">等待你的审核。</text>
    <view v-for="application in applications" :key="application.id" data-testid="course-application-card" class="surface application-card">
      <view class="row-between"><text class="applicant">{{ application.applicantName || application.userId }}</text><text class="pending">待审核</text></view>
      <text class="reason">{{ application.reason || '申请加入课程' }}</text>
      <text class="muted">{{ application.createdAt }}</text>
      <view class="actions">
        <button data-testid="course-application-reject" class="secondary-button" @tap="review(application, 'REJECT')">拒绝</button>
        <button data-testid="course-application-approve" class="primary-button" @tap="review(application, 'APPROVE')">批准加入</button>
      </view>
    </view>
    <view v-if="!applications.length" class="surface empty">目前没有待审核的申请。</view>
    <view class="pagination-control">
      <button v-if="hasMore" class="secondary-button" :loading="loading" @tap="load(false)">加载更多申请</button>
      <text v-else>已显示 {{ applications.length }} / {{ total }} 条</text>
    </view>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.applications-page { padding-top: 42rpx; }
.application-card { margin: 15rpx 0; padding: 22rpx; }
.applicant { color: #353b41; font-size: 24rpx; font-weight: 600; }
.pending { color: var(--secondary); font-size: 18rpx; }
.reason { display: block; margin: 14rpx 0 8rpx; color: #6d7175; font-size: 20rpx; }
.muted { color: #93979b; font-size: 17rpx; }
.actions { display: flex; gap: 12rpx; margin-top: 20rpx; }
.actions button { min-height: 70rpx; flex: 1; font-size: 20rpx; }
.empty { margin-top: 20rpx; padding: 36rpx; color: #8d9195; text-align: center; }
</style>
