<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { computed, ref } from 'vue'
import { api, upload } from '../services/api'
import { canManageCourse, notifyError, requireSession } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'
import { navigate } from '../services/router'

const courseId = ref('')
const course = ref(null)
const membersPage = usePagedList()
const members = membersPage.items
const hasMore = membersPage.hasMore
const loadingMore = membersPage.loading
const memberTotal = membersPage.total
const keyword = ref('')
const pendingCount = ref(0)
const busy = ref(false)
const importResult = ref(null)
const canManage = computed(() => canManageCourse(course.value, 'course.members.manage'))

onLoad(options => { courseId.value = options.courseId || '' })
onShow(load)

async function load(reset = true) {
  if (!courseId.value || !requireSession()) return
  try {
    const [courseInfo, applications] = await Promise.all([
      api.get(`/courses/${encodeURIComponent(courseId.value)}`),
      api.get(`/courses/${encodeURIComponent(courseId.value)}/join-applications?pageNum=1&pageSize=1&status=PENDING`)
    ])
    course.value = courseInfo
    pendingCount.value = applications.total || 0
    await membersPage.load((pageNum, pageSize) => api.get(pagedUrl(
      `/courses/${encodeURIComponent(courseId.value)}/members`,
      pageNum,
      pageSize,
      { keyword: keyword.value.trim() }
    )), reset)
  } catch (error) { notifyError(error) }
}

function searchMembers() {
  load(true)
}

function chooseCsv() {
  if (busy.value || !canManage.value) return
  const options = {
    count: 1,
    extension: ['csv'],
    success: async result => {
      const file = (result.tempFiles || [])[0]
      const path = file?.path || file?.tempFilePath
      const name = file?.name || file?.namePath?.split('/').pop() || 'members.csv'
      if (!file || !path || !name.toLowerCase().endsWith('.csv')) {
        return uni.showToast({ title: '请选择 UTF-8 CSV 文件', icon: 'none' })
      }
      if (file.size > 10 * 1024 * 1024) {
        return uni.showToast({ title: 'CSV 文件不能超过 10 MB', icon: 'none' })
      }
      busy.value = true
      importResult.value = null
      try {
        importResult.value = await upload(
          `/courses/${encodeURIComponent(courseId.value)}/members/import`,
          path
        )
        await load(true)
      } catch (error) { notifyError(error) }
      finally { busy.value = false }
    },
    fail: error => {
      if (!String(error?.errMsg || '').toLowerCase().includes('cancel')) notifyError(error)
    }
  }
  // #ifdef MP-WEIXIN
  uni.chooseMessageFile({ ...options, type: 'file' })
  // #endif
  // #ifndef MP-WEIXIN
  uni.chooseFile(options)
  // #endif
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
    memberTotal.value = Math.max(0, memberTotal.value - 1)
    uni.showToast({ title: '成员已移除', icon: 'success' })
  } catch (error) { notifyError(error) }
}

function openApplications() {
  navigate('courseApplications', { courseId: courseId.value })
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell members-page">
    <view class="eyebrow">COURSE COMMUNITY</view>
    <text class="display-title">一起学习的人。</text>
    <view class="surface application-banner" @tap="openApplications">
      <view><text class="banner-title">加入申请</text><text class="muted">待审核 {{ pendingCount }} 条</text></view><text class="arrow">↗</text>
    </view>
    <view v-if="canManage" class="surface import-card">
      <text class="banner-title">批量导入成员</text>
      <text class="muted">UTF-8 CSV，每行一个已有账号；首行可写 account，最多 500 行 / 10 MB。</text>
      <text class="csv-example">account&#10;student01&#10;student02</text>
      <button data-testid="course-member-import" class="secondary-button" :loading="busy" @tap="chooseCsv">选择 CSV 文件</button>
    </view>
    <view v-if="importResult" class="surface import-result">
      <text class="banner-title">导入完成：成功 {{ importResult.successCount }} 条，未导入 {{ importResult.failed?.length || 0 }} 条</text>
      <text v-for="error in importResult.failed || []" :key="`${error.row}-${error.account}`" class="muted">
        第 {{ error.row }} 行 · {{ error.account }} · {{ error.reason }}
      </text>
    </view>
    <view class="search-row">
      <input v-model="keyword" data-testid="course-member-search" class="form-input" placeholder="按姓名搜索成员" confirm-type="search" @confirm="searchMembers" />
      <button data-testid="course-member-search-submit" class="secondary-button" @tap="searchMembers">搜索</button>
    </view>
    <view class="member-list">
      <view v-for="(member, index) in members" :key="member.userId" data-testid="course-member-card" class="surface member-card">
        <view class="member-avatar">{{ (member.name || '学').charAt(0) }}</view>
        <view class="member-copy"><text class="member-name">{{ member.name }}</text><text class="muted">加入于 {{ member.joinedAt || '—' }}</text></view>
        <text class="member-status">{{ member.status }}</text>
        <text v-if="canManage" data-testid="course-member-remove" class="remove" @tap="removeMember(member)">移除</text>
      </view>
    </view>
    <view v-if="!members.length" class="surface empty"><text>暂时没有成员记录</text></view>
    <view class="pagination-control">
      <button v-if="hasMore" class="secondary-button" :loading="loadingMore" @tap="load(false)">加载更多成员</button>
      <text v-else>已显示 {{ members.length }} / {{ memberTotal }} 位成员</text>
    </view>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.members-page { padding-top: 42rpx; }
.import-card, .import-result { margin: 18rpx 0; padding: 18rpx; }
.import-card .muted { display: block; margin-top: 8rpx; color: #8d9195; font-size: 17rpx; line-height: 1.5; }
.import-card button { min-height: 64rpx; margin-top: 12rpx; font-size: 18rpx; }
.csv-example { display: block; margin-top: 10rpx; padding: 10rpx; border-radius: 9rpx; background: #edf0f3; color: #65737f; font: 17rpx/1.5 monospace; }
.import-result .muted { display: block; margin-top: 7rpx; color: #8d9195; font-size: 16rpx; }
.search-row { display: flex; align-items: center; gap: 10rpx; }
.search-row .form-input { min-width: 0; flex: 1; }
.search-row button { min-width: 110rpx; min-height: 78rpx; margin: 0 0 20rpx; font-size: 18rpx; }
.application-banner { display: flex; align-items: center; justify-content: space-between; margin: 22rpx 0; padding: 20rpx; }
.banner-title, .muted { display: block; }
.banner-title { color: var(--brand); font-size: 22rpx; font-weight: 600; }
.application-banner .muted { margin-top: 7rpx; color: #8d9195; font-size: 18rpx; }
.arrow { color: var(--secondary); font-size: 29rpx; }
.member-list { display: flex; flex-direction: column; gap: 12rpx; }
.member-card { display: flex; align-items: center; padding: 18rpx; }
.member-avatar { display: flex; width: 58rpx; height: 58rpx; align-items: center; justify-content: center; margin-right: 14rpx; border-radius: 50%; background: #e5eaee; color: #5a6570; font: 25rpx Georgia, serif; }
.member-copy { display: flex; flex: 1; flex-direction: column; }
.member-name { color: #3b4045; font-size: 22rpx; font-weight: 600; }
.member-copy .muted { margin-top: 6rpx; color: #909497; font-size: 16rpx; }
.member-status { margin-right: 12rpx; color: #687785; font-size: 17rpx; }
.remove { color: #64819c; font-size: 18rpx; }
.empty { padding: 38rpx; color: #8d9195; text-align: center; }
</style>
