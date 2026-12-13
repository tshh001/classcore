<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { api } from '../../services/api'
import { notifyError, pageData, requireSession } from '../../services/format'

const courseId = ref('')
const members = ref([])
const keyword = ref('')
const pendingCount = ref(0)

onLoad(options => { courseId.value = options.courseId || '' })
onShow(load)

async function load() {
  if (!courseId.value || !requireSession()) return
  try {
    const result = await api.get(`/courses/${encodeURIComponent(courseId.value)}/members?pageNum=1&pageSize=50&keyword=${encodeURIComponent(keyword.value.trim())}`)
    members.value = pageData(result)
    const applications = await api.get(`/courses/${encodeURIComponent(courseId.value)}/join-applications?pageNum=1&pageSize=1&status=PENDING`)
    pendingCount.value = applications.total || 0
  } catch (error) { notifyError(error) }
}

async function removeMember(member) {
  const confirmed = await new Promise(resolve => uni.showModal({
    title: '移除课程成员',
    content: `确认移除 ${member.name}？`,
    success: result => resolve(result.confirm),
    fail: () => resolve(false)
  }))
  if (!confirmed) return
  try {
    await api.delete(`/courses/${encodeURIComponent(courseId.value)}/members/${encodeURIComponent(member.userId)}`)
    members.value = members.value.filter(item => item.userId !== member.userId)
    uni.showToast({ title: '成员已移除', icon: 'success' })
  } catch (error) { notifyError(error) }
}
</script>

<template>
  <view class="app-shell members-page">
    <view class="eyebrow">COURSE COMMUNITY</view>
    <text class="display-title">一起学习的人。</text>
    <view class="surface application-banner" @tap="uni.navigateTo({ url: `/pages/course-applications/index?courseId=${courseId}` })">
      <view><text class="banner-title">加入申请</text><text class="muted">待审核 {{ pendingCount }} 条</text></view><text class="arrow">↗</text>
    </view>
    <input v-model="keyword" class="form-input" placeholder="按姓名搜索成员" confirm-type="search" @confirm="load" />
    <view class="member-list">
      <view v-for="(member, index) in members" :key="member.userId" class="surface member-card">
        <view class="member-avatar">{{ (member.name || '学').charAt(0) }}</view>
        <view class="member-copy"><text class="member-name">{{ member.name }}</text><text class="muted">加入于 {{ member.joinedAt || '—' }}</text></view>
        <text class="member-status">{{ member.status }}</text>
        <text class="remove" @tap="removeMember(member)">移除</text>
      </view>
    </view>
    <view v-if="!members.length" class="surface empty"><text>暂时没有成员记录</text></view>
  </view>
</template>

<style lang="scss" scoped>
.members-page { padding-top: 42rpx; }
.application-banner { display: flex; align-items: center; justify-content: space-between; margin: 22rpx 0; padding: 20rpx; }
.banner-title, .muted { display: block; }
.banner-title { color: var(--forest); font-size: 22rpx; font-weight: 600; }
.application-banner .muted { margin-top: 7rpx; color: #92958d; font-size: 18rpx; }
.arrow { color: var(--clay); font-size: 29rpx; }
.member-list { display: flex; flex-direction: column; gap: 12rpx; }
.member-card { display: flex; align-items: center; padding: 18rpx; }
.member-avatar { display: flex; width: 58rpx; height: 58rpx; align-items: center; justify-content: center; margin-right: 14rpx; border-radius: 50%; background: #e9eee5; color: #5a705e; font: 25rpx Georgia, serif; }
.member-copy { display: flex; flex: 1; flex-direction: column; }
.member-name { color: #3b453d; font-size: 22rpx; font-weight: 600; }
.member-copy .muted { margin-top: 6rpx; color: #96988f; font-size: 16rpx; }
.member-status { margin-right: 12rpx; color: #68856a; font-size: 17rpx; }
.remove { color: #b86048; font-size: 18rpx; }
.empty { padding: 38rpx; color: #92958d; text-align: center; }
</style>
