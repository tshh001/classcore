<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { api } from '../../services/api'
import { notifyError, pageData, requireSession } from '../../services/format'

const courseId = ref('')
const applications = ref([])

onLoad(options => { courseId.value = options.courseId || '' })
onShow(load)

async function load() {
  if (!courseId.value || !requireSession()) return
  try {
    const result = await api.get(`/courses/${encodeURIComponent(courseId.value)}/join-applications?pageNum=1&pageSize=50&status=PENDING`)
    applications.value = pageData(result)
  } catch (error) { notifyError(error) }
}

async function review(application, decision) {
  try {
    await api.post(`/courses/${encodeURIComponent(courseId.value)}/join-applications/${encodeURIComponent(application.id)}/review`, { status: decision })
    applications.value = applications.value.filter(item => item.id !== application.id)
    uni.showToast({ title: decision === 'APPROVE' ? '已批准加入' : '已拒绝申请', icon: 'success' })
  } catch (error) { notifyError(error) }
}
</script>

<template>
  <view class="app-shell applications-page">
    <view class="eyebrow">MEMBERSHIP REQUESTS</view>
    <text class="display-title">等待你的审核。</text>
    <view v-for="application in applications" :key="application.id" class="surface application-card">
      <view class="row-between"><text class="applicant">{{ application.applicantName || application.userId }}</text><text class="pending">待审核</text></view>
      <text class="reason">{{ application.reason || '申请加入课程' }}</text>
      <text class="muted">{{ application.createdAt }}</text>
      <view class="actions">
        <button class="secondary-button" @tap="review(application, 'REJECT')">拒绝</button>
        <button class="primary-button" @tap="review(application, 'APPROVE')">批准加入</button>
      </view>
    </view>
    <view v-if="!applications.length" class="surface empty">目前没有待审核的申请。</view>
  </view>
</template>

<style lang="scss" scoped>
.applications-page { padding-top: 42rpx; }
.application-card { margin: 15rpx 0; padding: 22rpx; }
.applicant { color: #354138; font-size: 24rpx; font-weight: 600; }
.pending { color: var(--clay); font-size: 18rpx; }
.reason { display: block; margin: 14rpx 0 8rpx; color: #6f756d; font-size: 20rpx; }
.muted { color: #999b93; font-size: 17rpx; }
.actions { display: flex; gap: 12rpx; margin-top: 20rpx; }
.actions button { min-height: 70rpx; flex: 1; font-size: 20rpx; }
.empty { margin-top: 20rpx; padding: 36rpx; color: #91958d; text-align: center; }
</style>
