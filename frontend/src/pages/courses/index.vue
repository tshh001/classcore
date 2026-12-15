<script setup>
import { onShow } from '@dcloudio/uni-app'
import { computed, reactive, ref } from 'vue'
import { api } from '../../services/api'
import { isTeacherOrAdmin, notifyError, pageData, queryString, requireSession } from '../../services/format'
import { pagedUrl, usePagedList } from '../../services/pagination'
import { usePageTransition } from '../../services/page-transition'

const courses = ref([])
const pageEntering = usePageTransition()
const applicationPage = usePagedList(10)
const applications = applicationPage.items
const applicationHasMore = applicationPage.hasMore
const applicationLoading = applicationPage.loading
const applicationTotal = applicationPage.total
const loading = ref(false)
const keyword = ref('')
const joinCode = ref('')
const showCreate = ref(false)
const canCreate = computed(isTeacherOrAdmin)
const courseForm = reactive({ name: '', semester: '', assessmentMethod: '' })
const pageNum = ref(1)
const total = ref(0)

onShow(() => {
  if (!requireSession()) return
  loadCourses(true)
  loadApplications(true)
})

async function loadCourses(reset = true) {
  if (!requireSession() || loading.value) return
  loading.value = true
  try {
    const nextPage = reset ? 1 : pageNum.value + 1
    const query = queryString({
      pageNum: String(nextPage),
      pageSize: '20',
      keyword: keyword.value.trim()
    })
    const result = await api.get(`/courses?${query}`)
    courses.value = reset ? pageData(result) : courses.value.concat(pageData(result))
    pageNum.value = nextPage
    total.value = result.total || 0
  } catch (error) {
    notifyError(error)
  } finally {
    loading.value = false
  }
}

async function loadApplications(reset = false) {
  if (!requireSession()) return
  try {
    await applicationPage.load((pageNum, pageSize) => api.get(pagedUrl('/course-join-applications/mine', pageNum, pageSize)), reset)
  } catch (error) { notifyError(error) }
}

function openCourse(course) {
  uni.navigateTo({ url: `/pages/course-detail/index?courseId=${encodeURIComponent(course.id)}` })
}

async function applyWithCode() {
  if (!joinCode.value.trim()) return uni.showToast({ title: '请先输入课程码', icon: 'none' })
  try {
    await api.post('/course-join-applications', { joinCode: joinCode.value.trim() })
    joinCode.value = ''
    uni.showToast({ title: '加入申请已提交', icon: 'success' })
    await Promise.all([loadCourses(true), loadApplications(true)])
  } catch (error) {
    notifyError(error)
  }
}

async function createCourse() {
  if (!courseForm.name.trim() || !courseForm.semester.trim()) {
    return uni.showToast({ title: '课程名称和学期不能为空', icon: 'none' })
  }
  try {
    const result = await api.post('/courses', {
      name: courseForm.name.trim(),
      semester: courseForm.semester.trim(),
      assessmentMethod: courseForm.assessmentMethod.trim()
    })
    showCreate.value = false
    Object.assign(courseForm, { name: '', semester: '', assessmentMethod: '' })
    await loadCourses(true)
    uni.navigateTo({ url: `/pages/course-detail/index?courseId=${encodeURIComponent(result.id)}` })
  } catch (error) {
    notifyError(error)
  }
}

function statusLabel(status) {
  return ({ PUBLISHED: '进行中', DRAFT: '草稿', PENDING_REVIEW: '审核中', REJECTED: '需修改' })[status] || status || '课程'
}
</script>

<template>
  <view :class="['app-shell', 'courses-page', { 'page-entering': pageEntering }]">
    <view class="eyebrow">YOUR CURRICULUM</view>
    <text class="display-title">课程，正在展开。</text>
    <text class="subtitle">在这里，找到下一段值得投入的时间。</text>

    <view class="search surface">
      <text class="search-icon">⌕</text>
      <input v-model="keyword" placeholder="搜索课程名称" confirm-type="search" @confirm="loadCourses(true)" />
      <text class="search-action" @tap="loadCourses(true)">搜索</text>
    </view>
    <view class="join-row surface">
      <view class="join-copy"><text class="join-title">加入一门课程</text><text class="muted">输入老师分享的课程码</text></view>
      <input v-model="joinCode" class="join-input" placeholder="课程码" maxlength="100" />
      <button class="join-button" @tap="applyWithCode">加入</button>
    </view>

    <view class="row-between course-heading"><text>我的课程</text><text>{{ total }} 门</text></view>
    <view v-if="courses.length" class="course-list">
      <view v-for="course in courses" :key="course.id" class="course-card surface" @tap="openCourse(course)">
        <view class="course-accent" />
        <view class="row-between"><text class="semester">{{ course.semester || '课程空间' }}</text><text class="status">{{ statusLabel(course.status) }}</text></view>
        <text class="course-name">{{ course.name }}</text>
        <view class="row-between bottom-line"><text>{{ course.assessmentMethod || '持续学习' }}</text><text class="arrow">↗</text></view>
      </view>
    </view>
    <view v-else class="empty surface">
      <text class="empty-mark">∅</text><text class="empty-title">还没有可显示的课程</text>
      <text class="muted">课程发布后，会出现在这个空间里。</text>
    </view>
    <view v-if="applications.length" class="applications">
      <view class="row-between course-heading"><text>加入申请</text><text>{{ applicationTotal }} 条</text></view>
      <view v-for="application in applications" :key="application.id" class="surface application-row">
        <view><text class="application-title">{{ application.courseName || application.courseId }}</text><text class="muted">{{ application.createdAt }}</text></view>
        <text :class="['application-status', { approved: application.status === 'APPROVED' }]">{{ application.status === 'PENDING' ? '待审核' : application.status === 'APPROVED' ? '已通过' : application.status === 'REJECTED' ? '未通过' : application.status }}</text>
      </view>
      <view class="pagination-control">
        <button v-if="applicationHasMore" class="secondary-button" :loading="applicationLoading" @tap="loadApplications()">加载更多申请</button>
        <text v-else>已显示 {{ applications.length }} / {{ applicationTotal }} 条</text>
      </view>
    </view>

    <button v-if="canCreate" class="primary-button create-toggle" @tap="showCreate = !showCreate">
      {{ showCreate ? '收起课程表单' : '＋ 创建课程' }}
    </button>
    <view v-if="showCreate" class="create-card surface">
      <text class="card-title">创建课程草稿</text>
      <input v-model="courseForm.name" class="form-input" placeholder="课程名称" maxlength="200" />
      <input v-model="courseForm.semester" class="form-input" placeholder="学期，例如 2026 秋季" maxlength="100" />
      <input v-model="courseForm.assessmentMethod" class="form-input" placeholder="考核方式（可选）" maxlength="100" />
      <button class="primary-button" @tap="createCourse">保存草稿</button>
    </view>
    <text v-if="loading" class="loading">正在整理课程…</text>
    <text v-else-if="courses.length < total" class="load-more" @tap="loadCourses(false)">继续加载</text>
  </view>
</template>

<style lang="scss" scoped>
.courses-page { padding-top: 45rpx; }
.subtitle { display: block; margin-top: -14rpx; color: var(--muted); font-size: 22rpx; }
.search { display: flex; height: 88rpx; align-items: center; margin: 30rpx 0 16rpx; padding: 0 20rpx; }
.search-icon { margin-right: 14rpx; color: var(--clay); font-size: 38rpx; }
.search input { min-width: 0; flex: 1; color: var(--ink); font-size: 23rpx; }
.search-action { padding-left: 18rpx; color: var(--clay); font-size: 21rpx; }
.join-row { display: flex; align-items: center; gap: 12rpx; padding: 18rpx; }
.join-copy { display: flex; flex: 1; flex-direction: column; min-width: 135rpx; }
.join-title { color: #3c463e; font-size: 21rpx; font-weight: 600; }
.join-copy .muted { margin-top: 6rpx; font-size: 16rpx; }
.join-input { width: 170rpx; height: 64rpx; padding: 0 12rpx; border: 1rpx solid #e6e5dd; border-radius: 12rpx; background: #fcfbf7; font-size: 20rpx; }
.join-button { height: 64rpx; margin: 0; padding: 0 18rpx; border-radius: 12rpx; background: #e9eee5; color: #42604a; font-size: 19rpx; line-height: 64rpx; }
.course-heading { margin: 32rpx 0 15rpx; color: #878b83; font-size: 20rpx; }
.course-list { display: flex; flex-direction: column; gap: 14rpx; }
.course-card { position: relative; overflow: hidden; padding: 22rpx 24rpx; }
.course-accent { position: absolute; top: 0; bottom: 0; left: 0; width: 7rpx; background: #78907d; }
.course-card:nth-child(3n + 2) .course-accent { background: #bd775c; }
.course-card:nth-child(3n + 3) .course-accent { background: #c4a765; }
.semester { color: #858981; font-size: 19rpx; }
.status { padding: 6rpx 12rpx; border-radius: 20rpx; background: #edf0e9; color: #58715e; font-size: 17rpx; }
.course-name { display: block; margin: 17rpx 0 19rpx; color: #303b33; font: 500 31rpx Georgia, serif; }
.bottom-line { color: #95978f; font-size: 18rpx; }
.arrow { color: var(--clay); font-size: 27rpx; }
.empty { display: flex; flex-direction: column; align-items: center; padding: 52rpx 20rpx; text-align: center; }
.empty-mark { color: var(--clay); font: 58rpx Georgia, serif; }
.empty-title { margin: 14rpx 0 8rpx; color: #424a43; font-size: 23rpx; }
.empty .muted { font-size: 19rpx; }
.create-toggle { margin-top: 24rpx; }
.create-card { margin-top: 16rpx; padding: 22rpx; }
.card-title { display: block; margin-bottom: 12rpx; color: var(--forest); font-size: 24rpx; font-weight: 600; }
.loading, .load-more { display: block; padding: 26rpx; color: #92958d; font-size: 19rpx; text-align: center; }
.application-row { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10rpx; padding: 16rpx; }
.application-title { display: block; max-width: 470rpx; overflow: hidden; color: #3d473f; font-size: 19rpx; text-overflow: ellipsis; white-space: nowrap; }
.application-row .muted { display: block; margin-top: 5rpx; color: #999b93; font-size: 15rpx; }
.application-status { color: #a45e49; font-size: 17rpx; }
.application-status.approved { color: #607c62; }
@media screen and (min-width: 768px) { .courses-page { max-width: 820px; } .course-list { display: grid; grid-template-columns: repeat(2, 1fr); } }
</style>
