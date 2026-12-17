<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { computed, reactive, ref } from 'vue'
import { api } from '../../services/api'
import { canManageCourse, notifyError, requireSession } from '../../services/format'

const courseId = ref('')
const course = ref(null)
const joinCode = ref('')
const showJoinCode = ref(false)
const activities = [
  { title: '测验与练习', subtitle: '课程作业与学习结果', route: 'quiz-list', color: 'sand' },
  { title: '题库', subtitle: '知识点与练习题', route: 'question-bank', color: 'clay' },
  { title: '课程讨论', subtitle: '研讨主题与同学交流', route: 'discussion-list', color: 'sage' },
  { title: '课程投票', subtitle: '参与课程中的选择', route: 'vote-list', color: 'gold' },
  { title: '课程资料', subtitle: '学习文件与资源', route: 'materials', color: 'blue' }
]
const canManage = computed(() => canManageCourse(course.value))
const statusNames = { PUBLISHED: '进行中', DRAFT: '草稿', PENDING_REVIEW: '审核中', REJECTED: '需修改' }

onLoad(options => { courseId.value = options.courseId || '' })
onShow(load)

async function load() {
  if (!courseId.value || !requireSession()) return
  try {
    course.value = await api.get(`/courses/${encodeURIComponent(courseId.value)}`)
  } catch (error) {
    notifyError(error)
  }
}

function open(route) {
  uni.navigateTo({ url: `/pages/${route}/index?courseId=${encodeURIComponent(courseId.value)}` })
}

async function submitReview() {
  try {
    course.value = await api.post(`/courses/${encodeURIComponent(courseId.value)}/submit-review`)
    uni.showToast({ title: '已提交课程审核', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function saveJoinCode() {
  if (joinCode.value.trim().length < 6) return uni.showToast({ title: '班级加入码至少需要 6 个字符', icon: 'none' })
  try {
    await api.put(`/courses/${encodeURIComponent(courseId.value)}/join-code`, { joinCode: joinCode.value.trim() })
    showJoinCode.value = false
    uni.showToast({ title: '班级加入码已更新', icon: 'success' })
  } catch (error) { notifyError(error) }
}

function managePeople() {
  uni.navigateTo({ url: `/pages/course-members/index?courseId=${encodeURIComponent(courseId.value)}` })
}

function viewApplications() {
  uni.navigateTo({ url: `/pages/course-applications/index?courseId=${encodeURIComponent(courseId.value)}` })
}
</script>

<template>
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
        <button v-if="['DRAFT', 'REJECTED'].includes(course.status)" class="secondary-button" @tap="submitReview">提交审核</button>
        <button class="secondary-button" @tap="managePeople">成员管理</button>
        <button class="secondary-button" @tap="viewApplications">加入申请</button>
      </view>
      <view v-if="canManage" class="join-code-card surface">
        <view><text class="join-title">班级加入码</text><text class="muted">此码只用于申请加入当前课程班级</text></view>
        <button class="text-action" @tap="showJoinCode = !showJoinCode">{{ showJoinCode ? '收起' : '设置' }}</button>
        <view v-if="showJoinCode" class="join-code-form">
          <input v-model="joinCode" class="form-input" placeholder="输入 6–100 位班级加入码" maxlength="100" />
          <button class="primary-button" @tap="saveJoinCode">保存班级加入码</button>
        </view>
      </view>

      <view class="section-head"><text class="eyebrow">EXPLORE THIS COURSE</text><text class="section-title">课程空间</text></view>
      <view class="activity-grid">
        <view v-for="(item, index) in activities" :key="item.route" class="activity-card surface" @tap="open(item.route)">
          <text class="activity-index">0{{ index + 1 }}</text>
          <text class="activity-title">{{ item.title }}</text>
          <text class="activity-subtitle">{{ item.subtitle }}</text>
          <text class="activity-arrow">↗</text>
        </view>
      </view>
      <view class="course-meta surface">
        <view><text class="meta-label">六位专业课程号</text><text class="meta-value">{{ course.courseNo || '旧课程未设置' }}</text></view>
        <view><text class="meta-label">研究生专业代码</text><text class="meta-value">{{ course.majorCode || '旧课程未设置' }}</text></view>
        <view><text class="meta-label">授课教师</text><text class="meta-value">{{ course.teacherId }}</text></view>
        <view><text class="meta-label">考核方式</text><text class="meta-value">{{ course.assessmentMethod || '未设置' }}</text></view>
      </view>
    </view>
    <view v-else class="loading">正在打开课程…</view>
  </view>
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
.join-code-card { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; margin-top: 16rpx; padding: 18rpx; }
.join-title, .muted { display: block; }
.join-title { color: #3d473f; font-size: 21rpx; font-weight: 600; }
.join-code-card .muted { margin-top: 6rpx; font-size: 17rpx; }
.text-action { margin: 0; padding: 8rpx 16rpx; background: transparent; color: var(--clay); font-size: 20rpx; }
.join-code-form { width: 100%; }
.join-code-form .primary-button { min-height: 72rpx; }
.section-head { margin: 35rpx 0 16rpx; }
.section-title { display: block; margin-top: 7rpx; color: var(--ink); font: 500 34rpx Georgia, serif; }
.activity-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 13rpx; }
.activity-card { position: relative; display: flex; min-height: 178rpx; flex-direction: column; padding: 19rpx; }
.activity-index { color: var(--clay); font: 19rpx Georgia, serif; }
.activity-title { margin-top: 18rpx; color: #344037; font-size: 23rpx; font-weight: 600; }
.activity-subtitle { margin-top: 7rpx; color: #92958d; font-size: 17rpx; }
.activity-arrow { position: absolute; right: 16rpx; bottom: 12rpx; color: var(--clay); font-size: 25rpx; }
.course-meta { display: flex; justify-content: space-between; gap: 12rpx; margin-top: 16rpx; padding: 18rpx; }
.meta-label, .meta-value { display: block; }
.meta-label { color: #94968e; font-size: 17rpx; }
.meta-value { max-width: 300rpx; margin-top: 8rpx; overflow: hidden; color: #414a42; font-size: 19rpx; text-overflow: ellipsis; white-space: nowrap; }
.loading { padding: 50rpx; color: var(--muted); text-align: center; }
@media screen and (min-width: 768px) { .detail-page { max-width: 900px; } .activity-grid { grid-template-columns: repeat(3, 1fr); } }
</style>
