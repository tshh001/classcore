<script setup>
import { onShow } from '@dcloudio/uni-app'
import { reactive, ref } from 'vue'
import SelectField from '../components/SelectField.vue'
import { api } from '../services/api'
import { isAdmin, notifyError, requireSession } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'
import { navigate } from '../services/router'

const activeTab = ref('overview')
const courseReviewPage = usePagedList()
const announcementPage = usePagedList()
const backupPage = usePagedList()
const courseReviews = courseReviewPage.items
const reviewHasMore = courseReviewPage.hasMore
const reviewLoading = courseReviewPage.loading
const reviewTotal = courseReviewPage.total
const announcements = announcementPage.items
const announcementHasMore = announcementPage.hasMore
const announcementLoading = announcementPage.loading
const announcementTotal = announcementPage.total
const backups = backupPage.items
const backupHasMore = backupPage.hasMore
const backupLoading = backupPage.loading
const backupTotal = backupPage.total
const operation = ref(null)
const backupPolicy = reactive({ enabled: false, cron: '0 0 2 * * *', retentionCount: 7 })
const announcementTypes = ref([])
const announcementForm = reactive({ title: '', content: '', type: '', pinned: false, startsAt: '', endsAt: '' })
const rejectReason = ref('')
const restoringId = ref('')
const confirmation = ref('')
const busy = ref(false)

onShow(() => {
  if (!requireSession()) return
  if (!isAdmin()) {
    uni.showToast({ title: '当前账号没有管理权限', icon: 'none' })
    navigate('home')
    return
  }
  load(true)
})

async function load(reset = true) {
  if (activeTab.value === 'review') {
    try {
      await courseReviewPage.load((pageNum, pageSize) => api.get(pagedUrl('/admin/courses/reviews', pageNum, pageSize, {
        status: 'PENDING_REVIEW'
      })), reset)
    }
    catch (error) { notifyError(error) }
  } else if (activeTab.value === 'announcements') {
    try {
      const tasks = [announcementPage.load((pageNum, pageSize) => api.get(pagedUrl('/admin/announcements', pageNum, pageSize)), reset)]
      if (reset) {
        tasks.push(api.get('/catalog/ANNOUNCEMENT_TYPE').then(items => {
          announcementTypes.value = Array.isArray(items) ? items.filter(item => item.status === 1) : []
          if (!announcementTypes.value.some(item => item.name === announcementForm.type)) {
            announcementForm.type = announcementTypes.value[0]?.name || ''
          }
        }))
      }
      await Promise.all(tasks)
    }
    catch (error) { notifyError(error) }
  } else if (activeTab.value === 'backups') {
    try {
      const tasks = [backupPage.load((pageNum, pageSize) => api.get(pagedUrl('/admin/backups', pageNum, pageSize)), reset)]
      if (reset) tasks.push(api.get('/admin/backup-policy').then(policy => Object.assign(backupPolicy, policy)))
      await Promise.all(tasks)
    } catch (error) { notifyError(error) }
  }
}

async function selectTab(tab) {
  activeTab.value = tab
  await load()
}

function openCourseManagement() {
  navigate('courses')
}

async function reviewCourse(course, status) {
  const reason = status === 'REJECTED' ? rejectReason.value.trim() : null
  if (status === 'REJECTED' && !reason) return uni.showToast({ title: '驳回时请填写原因', icon: 'none' })
  try {
    await api.post(`/admin/courses/${encodeURIComponent(course.id)}/review`, { status, reviewReason: reason })
    courseReviews.value = courseReviews.value.filter(item => item.id !== course.id)
    reviewTotal.value = Math.max(0, reviewTotal.value - 1)
    rejectReason.value = ''
    uni.showToast({ title: status === 'PUBLISHED' ? '课程已通过' : '已驳回课程', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function createAnnouncement() {
  if (!announcementForm.title.trim() || !announcementForm.content.trim()) {
    return uni.showToast({ title: '公告标题和正文不能为空', icon: 'none' })
  }
  if (!announcementForm.type) {
    return uni.showToast({ title: '请选择公告类型', icon: 'none' })
  }
  try {
    await api.post('/admin/announcements', {
      ...announcementForm,
      title: announcementForm.title.trim(),
      content: announcementForm.content.trim(),
      startsAt: announcementForm.startsAt || null,
      endsAt: announcementForm.endsAt || null
    })
    Object.assign(announcementForm, {
      title: '',
      content: '',
      type: announcementTypes.value[0]?.name || '',
      pinned: false,
      startsAt: '',
      endsAt: ''
    })
    await load()
    uni.showToast({ title: '公告已发布', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function deleteAnnouncement(item) {
  const confirmed = await new Promise(resolve => uni.showModal({
    title: '删除公告',
    content: `确认删除“${item.title}”？`,
    success: result => resolve(result.confirm),
    fail: () => resolve(false)
  }))
  if (!confirmed) return
  try {
    await api.delete(`/admin/announcements/${encodeURIComponent(item.id)}`)
    announcements.value = announcements.value.filter(row => row.id !== item.id)
    announcementTotal.value = Math.max(0, announcementTotal.value - 1)
  } catch (error) { notifyError(error) }
}

async function saveBackupPolicy() {
  try {
    await api.put('/admin/backup-policy', backupPolicy)
    uni.showToast({ title: '备份策略已保存', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function createBackup() {
  busy.value = true
  try {
    const result = await api.post('/admin/backups')
    operation.value = { id: result.id, status: result.status, message: '备份任务已提交' }
    await selectTab('backups')
  } catch (error) { notifyError(error) }
  finally { busy.value = false }
}

async function refreshOperation() {
  if (!operation.value?.id) return
  try { operation.value = await api.get(`/admin/operations/${encodeURIComponent(operation.value.id)}`) }
  catch (error) { notifyError(error) }
}

async function restoreBackup(backup) {
  if (restoringId.value !== backup.id) {
    restoringId.value = backup.id
    confirmation.value = ''
    return
  }
  if (confirmation.value !== `RESTORE ${backup.id}`) {
    return uni.showToast({ title: `请准确输入 RESTORE ${backup.id}`, icon: 'none' })
  }
  try {
    const result = await api.post(`/admin/backups/${encodeURIComponent(backup.id)}/restore`, { confirmation: confirmation.value })
    operation.value = { id: result.operationId, status: result.status, message: '恢复任务已提交' }
    restoringId.value = ''
    confirmation.value = ''
  } catch (error) { notifyError(error) }
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell admin-page">
    <view class="eyebrow">CLASSCORE · ADMINISTRATION</view>
    <text class="display-title">让秩序，支持成长。</text>
    <view class="admin-nav">
      <text :class="{ active: activeTab === 'overview' }" @tap="selectTab('overview')">概览</text>
      <text data-testid="admin-tab-review" :class="{ active: activeTab === 'review' }" @tap="selectTab('review')">课程审核</text>
      <text data-testid="admin-tab-announcements" :class="{ active: activeTab === 'announcements' }" @tap="selectTab('announcements')">公告</text>
      <text data-testid="admin-tab-backups" :class="{ active: activeTab === 'backups' }" @tap="selectTab('backups')">备份</text>
    </view>

    <template v-if="activeTab === 'overview'">
      <view data-testid="admin-course-management" class="surface admin-link course-management-link" @tap="openCourseManagement">
        <view><text class="link-title">课程教学管理</text><text class="muted">创建课程、维护教学班课程与加入码</text></view><text class="arrow">↗</text>
      </view>
      <view data-testid="admin-user-management" class="surface admin-link" @tap="navigate('adminUsers')">
        <view><text class="link-title">用户与角色</text><text class="muted">账号、状态与访问角色</text></view><text class="arrow">↗</text>
      </view>
      <view data-testid="admin-catalog-management" class="surface admin-link" @tap="navigate('adminTools', { tab: 'catalog' })">
        <view><text class="link-title">学院、专业与班级</text><text class="muted">维护学院、所属专业和教学班级</text></view><text class="arrow">↗</text>
      </view>
      <view data-testid="admin-tools" class="surface admin-link" @tap="navigate('adminTools')">
        <view><text class="link-title">审核与系统管理</text><text class="muted">题目、反馈、举报、目录、策略与审计</text></view><text class="arrow">↗</text>
      </view>
      <view v-for="item in [{ tab: 'review', title: '课程审核', copy: '查看新提交的课程' }, { tab: 'announcements', title: '公告管理', copy: '发布重要平台消息' }, { tab: 'backups', title: '本地备份', copy: '配置保留策略与恢复任务' }]" :key="item.tab" :data-testid="`admin-overview-${item.tab}`" class="surface admin-link" @tap="selectTab(item.tab)">
        <view><text class="link-title">{{ item.title }}</text><text class="muted">{{ item.copy }}</text></view><text class="arrow">↗</text>
      </view>
    </template>

    <template v-else-if="activeTab === 'review'">
      <view v-for="course in courseReviews" :key="course.id" data-testid="course-review-card" class="surface review-card">
        <text class="review-title">{{ course.name }}</text><text class="muted">{{ course.semester }} · 教师 {{ course.teacherId }}</text>
        <input v-model="rejectReason" data-testid="course-review-reason" class="form-input" placeholder="如需驳回，请填写原因" maxlength="500" />
        <view class="review-actions">
          <button data-testid="course-review-reject" class="secondary-button" @tap="reviewCourse(course, 'REJECTED')">驳回</button>
          <button data-testid="course-review-approve" class="primary-button" @tap="reviewCourse(course, 'PUBLISHED')">通过并发布</button>
        </view>
      </view>
      <view v-if="!courseReviews.length" class="surface empty">目前没有待审核课程。</view>
      <view class="pagination-control">
        <button v-if="reviewHasMore" class="secondary-button" :loading="reviewLoading" @tap="load(false)">加载更多课程</button>
        <text v-else>已显示 {{ courseReviews.length }} / {{ reviewTotal }} 门</text>
      </view>
    </template>

    <template v-else-if="activeTab === 'announcements'">
      <view class="surface create-card">
        <text class="section-title">发布公告</text>
        <input v-model="announcementForm.title" data-testid="announcement-title" class="form-input" placeholder="公告标题" maxlength="200" />
        <textarea v-model="announcementForm.content" data-testid="announcement-content" class="text-area" placeholder="公告正文" />
        <SelectField
          test-id="announcement-type"
          :model-value="announcementForm.type"
          :options="announcementTypes"
          value-key="name"
          placeholder="选择公告类型"
          @change="announcementForm.type = $event"
        />
        <input v-model="announcementForm.startsAt" class="form-input" placeholder="生效时间（可选，YYYY-MM-DDTHH:mm:ss）" />
        <input v-model="announcementForm.endsAt" class="form-input" placeholder="失效时间（可选，YYYY-MM-DDTHH:mm:ss）" />
        <label class="pin-toggle"><switch data-testid="announcement-pin" :checked="announcementForm.pinned" color="#576470" @change="announcementForm.pinned = $event.detail.value" />置顶公告</label>
        <button data-testid="announcement-publish" class="primary-button" @tap="createAnnouncement">发布公告</button>
      </view>
      <view v-for="item in announcements" :key="item.id" data-testid="announcement-item" class="surface announcement-item">
        <view><text class="review-title">{{ item.title }}</text><text class="muted">{{ item.type }}</text></view>
        <text data-testid="announcement-delete" class="delete-link" @tap="deleteAnnouncement(item)">删除</text>
      </view>
      <view class="pagination-control">
        <button v-if="announcementHasMore" class="secondary-button" :loading="announcementLoading" @tap="load(false)">加载更多公告</button>
        <text v-else>已显示 {{ announcements.length }} / {{ announcementTotal }} 条</text>
      </view>
    </template>

    <template v-else>
      <view class="surface backup-policy">
        <text class="section-title">自动备份策略</text>
        <label class="pin-toggle"><switch :checked="backupPolicy.enabled" color="#576470" @change="backupPolicy.enabled = $event.detail.value" />启用定时备份</label>
        <input v-model="backupPolicy.cron" data-testid="backup-cron" class="form-input" placeholder="Spring Cron，例如 0 0 2 * * *" />
        <input v-model.number="backupPolicy.retentionCount" data-testid="backup-retention" class="form-input" type="number" placeholder="保留份数" />
        <button data-testid="backup-policy-save" class="secondary-button" @tap="saveBackupPolicy">保存策略</button>
        <button data-testid="backup-create" class="primary-button" :loading="busy" @tap="createBackup">立即创建备份</button>
      </view>
      <view v-if="operation" class="surface operation-card">
        <view><text class="review-title">任务 {{ operation.id }}</text><text class="muted">{{ operation.status }} · {{ operation.message }}</text></view>
        <text class="text-action" @tap="refreshOperation">刷新</text>
      </view>
      <view v-for="backup in backups" :key="backup.id" data-testid="backup-item" class="surface backup-item">
        <view class="backup-copy"><text class="review-title">本地备份</text><text class="muted">{{ backup.createdAt }} · {{ backup.status }}</text></view>
        <text v-if="backup.status === 'SUCCEEDED'" data-testid="backup-restore-open" class="text-action" @tap="restoreBackup(backup)">恢复</text>
        <view v-if="restoringId === backup.id" class="restore-form">
          <text class="muted">请确认这是你要恢复的备份，并输入：</text>
          <text data-testid="backup-confirmation-code" class="confirmation-code">RESTORE {{ backup.id }}</text>
          <input v-model="confirmation" data-testid="backup-confirmation" class="form-input" placeholder="输入确认文本" />
          <button data-testid="backup-restore-submit" class="secondary-button" @tap="restoreBackup(backup)">提交恢复任务</button>
        </view>
      </view>
      <view v-if="!backups.length" class="surface empty">还没有备份记录。</view>
      <view class="pagination-control">
        <button v-if="backupHasMore" class="secondary-button" :loading="backupLoading" @tap="load(false)">加载更多备份</button>
        <text v-else>已显示 {{ backups.length }} / {{ backupTotal }} 条</text>
      </view>
    </template>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.admin-page { padding-top: 42rpx; padding-bottom: 42rpx; }
.admin-nav { display: flex; gap: 20rpx; overflow-x: auto; margin: 20rpx 0; border-bottom: 1rpx solid #dce2e8; white-space: nowrap; }
.admin-nav text { padding: 12rpx 1rpx; color: #93979b; font-size: 19rpx; }
.admin-nav .active { border-bottom: 4rpx solid var(--secondary); color: var(--brand); font-weight: 600; }
.admin-link { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12rpx; padding: 20rpx; }
.link-title { display: block; color: #393f44; font-size: 22rpx; font-weight: 600; }
.muted { display: block; margin-top: 6rpx; color: #909497; font-size: 17rpx; }
.arrow { color: var(--secondary); font-size: 28rpx; }
.review-card, .create-card, .backup-policy { margin-bottom: 14rpx; padding: 19rpx; }
.review-title { display: block; color: #3b4045; font-size: 21rpx; font-weight: 600; }
.review-actions { display: flex; gap: 10rpx; }
.review-actions button { min-height: 66rpx; flex: 1; font-size: 19rpx; }
.empty { padding: 35rpx; color: #8d9195; text-align: center; }
.section-title { display: block; margin-bottom: 12rpx; color: var(--brand); font: 500 24rpx Georgia, serif; }
.text-area { width: auto; min-height: 130rpx; margin: 12rpx 0; padding: 14rpx; border: 1rpx solid #dde2e6; border-radius: 12rpx; background: #f8fafb; font-size: 20rpx; }
.pin-toggle { display: flex; align-items: center; margin: 10rpx 0; color: #686c6f; font-size: 18rpx; }
.pin-toggle switch { margin-left: -10rpx; transform: scale(.8); }
.create-card button, .backup-policy button { margin-top: 9rpx; }
.announcement-item, .backup-item, .operation-card { display: flex; align-items: center; justify-content: space-between; margin-bottom: 11rpx; padding: 17rpx; }
.delete-link { color: #64819c; font-size: 18rpx; }
.backup-copy { flex: 1; }
.operation-card .text-action, .text-action { color: var(--secondary); font-size: 18rpx; }
.restore-form { width: 100%; margin-top: 15rpx; }
.confirmation-code { display: block; margin: 8rpx 0; color: #5c7891; font-family: monospace; font-size: 17rpx; }
.backup-item { flex-wrap: wrap; }
.backup-item .restore-form { flex-basis: 100%; }
</style>
