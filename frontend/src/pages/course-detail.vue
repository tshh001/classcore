<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { computed, reactive, ref } from 'vue'
import { api } from '../services/api'
import { canManageCourse, hasPermission, notifyError, requireSession } from '../services/format'
import { navigate } from '../services/router'

const courseId = ref('')
const courseCode = ref('')
const course = ref(null)
const refreshingJoinCode = ref(false)
const noticeOpen = ref(false)
const noticeTitle = ref('')
const noticeContent = ref('')
const sendingNotice = ref(false)
const baseActivities = [
  { title: '测验与练习', subtitle: '课程作业与学习结果', route: 'quizList', permission: 'menu.assessment', operation: 'assessment.read', color: 'sand' },
  { title: '题库', subtitle: '知识点与练习题', route: 'questionBank', permission: 'menu.question-bank', operation: 'question-bank.manage', color: 'clay' },
  { title: '课程讨论', subtitle: '研讨主题与同学交流', route: 'discussionList', permission: 'menu.discussion', operation: 'discussion.read', color: 'sage' },
  { title: '课程投票', subtitle: '参与课程中的选择', route: 'voteList', permission: 'menu.votes', operation: 'vote.read', color: 'gold' },
  { title: '课程资料', subtitle: '学习文件与资源', route: 'materials', permission: 'menu.materials', operation: 'material.read', color: 'blue' }
]
const canManage = computed(() => canManageCourse(course.value))
const canSubmitReview = computed(() => canManageCourse(course.value, 'course.review'))
const canArchive = computed(() => canManageCourse(course.value, 'course.archive'))
const canRestore = computed(() => canManageCourse(course.value, 'course.manage'))
const canManageMembers = computed(() => canManageCourse(course.value, 'course.members.manage'))
const canViewApplications = computed(() => canManageCourse(course.value, 'course.applications.manage'))
const canManageNotifications = computed(() => canManageCourse(course.value, 'notification.manage'))
const canManageJoinCode = computed(() => canManageCourse(course.value, 'course.manage'))
const activities = computed(() => baseActivities.filter(item =>
  hasPermission(item.permission) && hasPermission(item.operation)
))
const statusNames = { PUBLISHED: '进行中', DRAFT: '草稿', PENDING_REVIEW: '审核中', REJECTED: '需修改', ARCHIVED: '已归档' }

onLoad(options => {
  courseId.value = options.courseId || ''
  courseCode.value = options.courseCode || ''
})
onShow(load)

async function load() {
  if (!courseId.value || !requireSession()) return
  try {
    const codeQuery = courseCode.value ? `?courseCode=${encodeURIComponent(courseCode.value)}` : ''
    course.value = await api.get(`/courses/${encodeURIComponent(courseId.value)}${codeQuery}`)
  } catch (error) {
    notifyError(error)
  }
}

function open(route) {
  navigate(route, { courseId: courseId.value })
}

async function submitReview() {
  try {
    course.value = await api.post(`/courses/${encodeURIComponent(courseId.value)}/submit-review`)
    uni.showToast({ title: '已提交课程审核', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function archiveCourse() {
  const confirmed = await new Promise(resolve => uni.showModal({
    title: '归档课程',
    content: '课程将从可加入课程中隐藏，但课程资料、成员和历史记录会保留。是否继续？',
    success: result => resolve(result.confirm),
    fail: () => resolve(false)
  }))
  if (!confirmed) return
  try {
    await api.post(`/courses/${encodeURIComponent(courseId.value)}/archive`)
    course.value.status = 'ARCHIVED'
    uni.showToast({ title: '课程已归档，历史数据已保留', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function restoreCourse() {
  try {
    course.value = await api.post(`/courses/${encodeURIComponent(courseId.value)}/restore`)
    uni.showToast({ title: '课程已恢复为草稿，重新发布前需提交审核', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function refreshJoinCode() {
  const confirmed = !course.value?.joinCode || await new Promise(resolve => uni.showModal({
    title: '重新生成加入码',
    content: '旧加入码将立即失效，是否继续？',
    success: result => resolve(result.confirm),
    fail: () => resolve(false)
  }))
  if (!confirmed) return
  refreshingJoinCode.value = true
  try {
    const result = await api.put(`/courses/${encodeURIComponent(courseId.value)}/join-code`)
    course.value.joinCode = result.joinCode
    uni.showToast({ title: '已生成新的加入码', icon: 'success' })
  } catch (error) {
    notifyError(error)
  } finally {
    refreshingJoinCode.value = false
  }
}

function copyJoinCode() {
  if (!course.value?.joinCode) return
  uni.setClipboardData({
    data: course.value.joinCode,
    success: () => uni.showToast({ title: '加入码已复制', icon: 'success' }),
    fail: () => uni.showToast({ title: '复制失败，请手动记录', icon: 'none' })
  })
}

function managePeople() {
  navigate('courseMembers', { courseId: courseId.value })
}

function viewApplications() {
  navigate('courseApplications', { courseId: courseId.value })
}

async function sendCourseNotice() {
  if (!noticeTitle.value.trim() || !noticeContent.value.trim() || sendingNotice.value) {
    return uni.showToast({ title: '请填写通知标题和正文', icon: 'none' })
  }
  sendingNotice.value = true
  try {
    const result = await api.post(`/courses/${encodeURIComponent(courseId.value)}/notifications`, {
      title: noticeTitle.value.trim(),
      content: noticeContent.value.trim()
    })
    noticeTitle.value = ''
    noticeContent.value = ''
    noticeOpen.value = false
    uni.showToast({ title: `已发送给 ${result.recipientCount} 位课程成员`, icon: 'success' })
  } catch (error) { notifyError(error) }
  finally { sendingNotice.value = false }
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell detail-page">
    <view v-if="course">
      <view class="eyebrow">COURSE OVERVIEW</view>
      <view class="course-hero">
        <text class="term">{{ course.semester || 'LEARNING SPACE' }}</text>
        <text class="course-title">{{ course.name }}</text>
        <text class="course-status">{{ statusNames[course.status] || course.status }}</text>
        <text class="course-monogram">C</text>
      </view>

      <view v-if="canManage" class="management-row">
        <button v-if="['DRAFT', 'REJECTED'].includes(course.status)" class="secondary-button" @tap="navigate('courseEdit', { courseId: courseId })">编辑课程</button>
        <button v-if="canSubmitReview && ['DRAFT', 'REJECTED'].includes(course.status)" class="secondary-button" @tap="submitReview">提交审核</button>
        <button v-if="canArchive && ['DRAFT', 'PUBLISHED', 'REJECTED'].includes(course.status)" class="secondary-button" @tap="archiveCourse">归档课程</button>
        <button v-if="canRestore && course.status === 'ARCHIVED'" class="secondary-button" @tap="restoreCourse">恢复为草稿</button>
        <button v-if="canManageMembers" class="secondary-button" @tap="managePeople">成员管理</button>
        <button v-if="canViewApplications" class="secondary-button" @tap="viewApplications">加入申请</button>
      </view>
      <view v-if="canManageNotifications" class="surface notice-composer">
        <button v-if="!noticeOpen" class="secondary-button" @tap="noticeOpen = true">给课程成员发通知</button>
        <template v-else>
          <text class="join-title">发送课程通知</text>
          <input v-model="noticeTitle" class="form-input" placeholder="通知标题" maxlength="200" />
          <textarea v-model="noticeContent" class="notice-input" placeholder="通知正文" maxlength="10000" />
          <view class="notice-actions">
            <button class="secondary-button" @tap="noticeOpen = false">取消</button>
            <button class="primary-button" :loading="sendingNotice" @tap="sendCourseNotice">发送给课程成员</button>
          </view>
        </template>
      </view>
      <view v-if="canManageJoinCode" class="join-code-card surface">
        <view class="join-code-copy">
          <text class="join-title">课程教学班加入码</text>
          <text class="join-code-value">{{ course.joinCode || '尚未生成' }}</text>
          <text class="muted">系统生成的 8 位唯一代码；学生提交后仍需教师审核</text>
        </view>
        <view class="join-code-actions">
          <button v-if="course.joinCode" class="secondary-button" @tap="copyJoinCode">复制</button>
          <button class="primary-button" :loading="refreshingJoinCode" @tap="refreshJoinCode">{{ course.joinCode ? '重新生成' : '生成加入码' }}</button>
        </view>
      </view>

      <view v-if="courseCode && !canManage" class="surface code-lookup-note">通过课程码查找的课程仅展示基本信息；课程资源需加入对应教学班后访问。</view>
      <template v-if="!courseCode || canManage">
      <view class="section-head"><text class="eyebrow">EXPLORE THIS COURSE</text><text class="section-title">课程空间</text></view>
      <view class="activity-grid">
        <view v-for="(item, index) in activities" :key="item.route" class="activity-card surface" @tap="open(item.route)">
          <text class="activity-index">0{{ index + 1 }}</text>
          <text class="activity-title">{{ item.title }}</text>
          <text class="activity-subtitle">{{ item.subtitle }}</text>
          <text class="activity-arrow">↗</text>
        </view>
      </view>
      </template>
      <view class="course-meta surface">
        <view><text class="meta-label">六位专业号</text><text class="meta-value">{{ course.courseNo || '旧课程未设置' }}</text></view>
        <view><text class="meta-label">研究生专业代码</text><text class="meta-value">{{ course.majorCode || '旧课程未设置' }}</text></view>
        <view><text class="meta-label">教学班</text><text class="meta-value">{{ course.classNumber ? `${course.classNumber}班` : '历史课程未关联' }}</text></view>
        <view><text class="meta-label">授课教师</text><text class="meta-value">{{ course.teacherName || '未设置姓名' }}</text></view>
        <view><text class="meta-label">考核方式</text><text class="meta-value">{{ course.assessmentMethod || '未设置' }}</text></view>
      </view>
    </view>
    <view v-else class="loading">正在打开课程…</view>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.detail-page { padding-top: 42rpx; }
.course-hero { position: relative; min-height: 300rpx; overflow: hidden; margin-top: 22rpx; padding: 32rpx; border-radius: 26rpx; background: #dfe5d6; }
.term { position: relative; z-index: 1; color: #697766; font-size: 20rpx; letter-spacing: 2rpx; }
.course-title { position: relative; z-index: 1; display: block; max-width: 520rpx; margin-top: 42rpx; color: var(--forest); font: 500 42rpx/1.35 Georgia, serif; }
.course-status { position: relative; z-index: 1; display: inline-block; margin-top: 20rpx; padding: 8rpx 14rpx; border-radius: 20rpx; background: rgba(255,255,255,.62); color: #58715e; font-size: 18rpx; }
.course-monogram { position: absolute; right: 4rpx; bottom: -96rpx; color: rgba(41,61,52,.08); font: 390rpx/1 Georgia, serif; }
.management-row { display: flex; gap: 10rpx; margin-top: 15rpx; }
.management-row button { min-width: 0; flex: 1; height: 66rpx; margin: 0; padding: 0 8rpx; font-size: 18rpx; }
.notice-composer { margin-top: 14rpx; padding: 18rpx; }
.notice-composer > .secondary-button { width: 100%; margin: 0; }
.notice-composer .form-input { margin-top: 14rpx; }
.notice-input { box-sizing: border-box; width: 100%; min-height: 150rpx; margin-top: 12rpx; padding: 14rpx; border: 1rpx solid #e3e3da; border-radius: 12rpx; background: #fffefa; color: var(--ink); font-size: 20rpx; }
.notice-actions { display: flex; gap: 10rpx; margin-top: 12rpx; }
.notice-actions button { min-width: 0; flex: 1; margin: 0; font-size: 17rpx; }
.join-code-card { display: flex; align-items: center; justify-content: space-between; gap: 18rpx; margin-top: 16rpx; padding: 20rpx; }
.join-code-copy { min-width: 0; flex: 1; }
.join-title, .muted { display: block; }
.join-title { color: #3d473f; font-size: 21rpx; font-weight: 600; }
.join-code-value { display: block; margin: 10rpx 0 7rpx; color: var(--forest); font: 700 34rpx/1 Georgia, serif; letter-spacing: 5rpx; }
.join-code-card .muted { margin-top: 6rpx; font-size: 17rpx; }
.join-code-actions { display: flex; flex-direction: column; gap: 8rpx; }
.join-code-actions button { min-width: 150rpx; min-height: 62rpx; margin: 0; font-size: 18rpx; }
.section-head { margin: 35rpx 0 16rpx; }
.section-title { display: block; margin-top: 7rpx; color: var(--ink); font: 500 34rpx Georgia, serif; }
.activity-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 13rpx; }
.activity-card { position: relative; display: flex; min-height: 178rpx; flex-direction: column; padding: 19rpx; }
.activity-index { color: var(--clay); font: 19rpx Georgia, serif; }
.activity-title { margin-top: 18rpx; color: #344037; font-size: 23rpx; font-weight: 600; }
.activity-subtitle { margin-top: 7rpx; color: #92958d; font-size: 17rpx; }
.activity-arrow { position: absolute; right: 16rpx; bottom: 12rpx; color: var(--clay); font-size: 25rpx; }
.course-meta { display: flex; justify-content: space-between; gap: 12rpx; margin-top: 16rpx; padding: 18rpx; }
.code-lookup-note { margin-top: 18rpx; padding: 18rpx; color: var(--muted); font-size: 18rpx; line-height: 1.6; }
.meta-label, .meta-value { display: block; }
.meta-label { color: #94968e; font-size: 17rpx; }
.meta-value { max-width: 300rpx; margin-top: 8rpx; overflow: hidden; color: #414a42; font-size: 19rpx; text-overflow: ellipsis; white-space: nowrap; }
.loading { padding: 50rpx; color: var(--muted); text-align: center; }
@media screen and (min-width: 768px) { .detail-page { max-width: 760px; } .activity-grid { grid-template-columns: repeat(3, 1fr); } }
</style>
