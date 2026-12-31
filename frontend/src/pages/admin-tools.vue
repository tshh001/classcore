<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { reactive, ref } from 'vue'
import SelectField from '../components/SelectField.vue'
import { api } from '../services/api'
import { isAdmin, notifyError, requireSession } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'

const activeTab = ref('statistics')
const tabs = [
  { id: 'statistics', label: '统计' },
  { id: 'catalog', label: '学院、专业与班级' },
  { id: 'questions', label: '题目审核' },
  { id: 'feedback', label: '反馈' },
  { id: 'reports', label: '举报' },
  { id: 'activities', label: '活动' },
  { id: 'storage', label: '存储策略' },
  { id: 'backups', label: '备份恢复' },
  { id: 'grade-corrections', label: '成绩更正' },
  { id: 'settings', label: '系统设置' },
  { id: 'audit', label: '审计日志' }
]

const overview = ref(null)
const statisticsFilter = reactive({ semester: '', departmentId: '' })
const catalogKind = ref('DEPARTMENT')
const catalogItems = ref([])
const departments = ref([])
const majors = ref([])
const catalogForm = reactive({
  id: '', name: '', code: '', courseNo: '', departmentId: '', majorId: '',
  classNumber: '', status: 1, sort: 0
})
const questionFilter = reactive({ status: 'PENDING' })
const feedbackFilter = reactive({ status: 'PENDING', category: '' })
const activityFilter = reactive({ type: '', status: '' })
const auditFilter = reactive({ userId: '', type: '', from: '', to: '' })
const correctionCandidatePage = usePagedList()
const correctionRequestPage = usePagedList()
const correctionCandidates = correctionCandidatePage.items
const correctionRequests = correctionRequestPage.items
const correctionCandidateHasMore = correctionCandidatePage.hasMore
const correctionCandidateLoading = correctionCandidatePage.loading
const correctionRequestHasMore = correctionRequestPage.hasMore
const correctionRequestLoading = correctionRequestPage.loading
const selectedCorrectionCandidate = ref(null)
const correctionReason = ref('')
const storagePolicy = reactive({ maxFileBytes: 104857600, allowedExtensionsText: '', retentionDays: '' })
const backupPolicy = reactive({ enabled: false, cron: '0 0 2 * * *', retentionCount: 7 })
const backupPolicyLoaded = ref(false)
const settings = reactive({ defaultActivityMinutes: '', reminderMinutesBefore: '' })
const questionReasons = reactive({})
const feedbackReplies = reactive({})
const closingActivityId = ref('')
const activityCloseReason = ref('')
const busy = ref(false)

const questionPage = usePagedList()
const feedbackPage = usePagedList()
const reportPage = usePagedList()
const activityPage = usePagedList()
const auditPage = usePagedList()
const backupPage = usePagedList()
const questions = questionPage.items
const questionHasMore = questionPage.hasMore
const questionLoading = questionPage.loading
const questionTotal = questionPage.total
const feedback = feedbackPage.items
const feedbackHasMore = feedbackPage.hasMore
const feedbackLoading = feedbackPage.loading
const feedbackTotal = feedbackPage.total
const reports = reportPage.items
const reportHasMore = reportPage.hasMore
const reportLoading = reportPage.loading
const reportTotal = reportPage.total
const activities = activityPage.items
const activityHasMore = activityPage.hasMore
const activityLoading = activityPage.loading
const activityTotal = activityPage.total
const auditLogs = auditPage.items
const auditHasMore = auditPage.hasMore
const auditLoading = auditPage.loading
const auditTotal = auditPage.total
const backups = backupPage.items
const backupHasMore = backupPage.hasMore
const backupLoading = backupPage.loading
const backupTotal = backupPage.total
const operationStates = ref([])

onLoad(options => {
  if (options.tab === 'catalog') activeTab.value = 'catalog'
})

onShow(() => {
  if (!requireSession()) return
  if (!isAdmin()) {
    uni.showToast({ title: '当前账号没有管理权限', icon: 'none' })
    uni.navigateBack()
    return
  }
  loadTab(true)
})

async function selectTab(tab) {
  activeTab.value = tab
  await loadTab(true)
}

async function loadPage(list, path, params, reset) {
  return list.load((pageNum, pageSize) => api.get(pagedUrl(path, pageNum, pageSize, params)), reset)
}

async function loadTab(reset = true) {
  try {
    if (activeTab.value === 'statistics') {
      overview.value = await api.get(`/admin/statistics/overview${query(statisticsFilter)}`)
    } else if (activeTab.value === 'catalog') {
      const requests = [api.get(`/catalog/${catalogKind.value}`)]
      if (catalogKind.value === 'MAJOR') requests.push(api.get('/catalog/DEPARTMENT'))
      if (catalogKind.value === 'CLASS') requests.push(api.get('/catalog/MAJOR'))
      const [result, relatedItems] = await Promise.all(requests)
      catalogItems.value = Array.isArray(result) ? result : []
      if (catalogKind.value === 'MAJOR') departments.value = Array.isArray(relatedItems) ? relatedItems : []
      if (catalogKind.value === 'CLASS') majors.value = Array.isArray(relatedItems) ? relatedItems : []
    } else if (activeTab.value === 'questions') {
      await loadPage(questionPage, '/admin/question-reviews', questionFilter, reset)
    } else if (activeTab.value === 'feedback') {
      await loadPage(feedbackPage, '/admin/feedback', feedbackFilter, reset)
    } else if (activeTab.value === 'reports') {
      await loadPage(reportPage, '/admin/content-reports', {}, reset)
    } else if (activeTab.value === 'activities') {
      await loadPage(activityPage, '/admin/activities', activityFilter, reset)
    } else if (activeTab.value === 'storage') {
      const policy = await api.get('/admin/storage-policy')
      Object.assign(storagePolicy, {
        maxFileBytes: policy.maxFileBytes,
        allowedExtensionsText: (policy.allowedExtensions || []).join(', '),
        retentionDays: policy.retentionDays ?? ''
      })
    } else if (activeTab.value === 'backups') {
      if (reset || !backupPolicyLoaded.value) {
        Object.assign(backupPolicy, await api.get('/admin/backup-policy'))
        backupPolicyLoaded.value = true
      }
      await loadPage(backupPage, '/admin/backups', {}, reset)
    } else if (activeTab.value === 'settings') {
      Object.assign(settings, await api.get('/admin/settings'))
    } else if (activeTab.value === 'grade-corrections') {
      await Promise.all([
        loadPage(correctionCandidatePage, '/admin/grade-corrections/eligible-attempts', {}, reset),
        loadPage(correctionRequestPage, '/admin/grade-corrections', {}, reset)
      ])
    } else if (activeTab.value === 'audit') {
      await loadPage(auditPage, '/admin/audit-logs', auditFilter, reset)
    }
  } catch (error) {
    notifyError(error)
  }
}

async function createGradeCorrectionRequest() {
  if (!selectedCorrectionCandidate.value) return uni.showToast({ title: '请选择一条已公布成绩', icon: 'none' })
  if (correctionReason.value.trim().length < 5) return uni.showToast({ title: '请填写至少 5 个字符的更正原因', icon: 'none' })
  try {
    await api.post('/admin/grade-corrections', {
      attemptId: selectedCorrectionCandidate.value.attemptId,
      reason: correctionReason.value.trim()
    })
    selectedCorrectionCandidate.value = null
    correctionReason.value = ''
    await Promise.all([
      loadPage(correctionCandidatePage, '/admin/grade-corrections/eligible-attempts', {}, true),
      loadPage(correctionRequestPage, '/admin/grade-corrections', {}, true)
    ])
    uni.showToast({ title: '已通知任课教师处理', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function showCorrectionItems(item) {
  try {
    const items = await api.get(`/grade-corrections/${encodeURIComponent(item.id)}/items`)
    const content = items.map(change =>
      `${change.questionId}: ${change.oldScore ?? '—'} → ${change.newScore}${change.newComment ? `\n${change.newComment}` : ''}`
    ).join('\n\n') || '无逐题记录'
    uni.showModal({ title: '逐题成绩更正记录', content, showCancel: false })
  } catch (error) { notifyError(error) }
}

function query(params) {
  const search = Object.entries(params)
    .filter(([, value]) => value !== '' && value !== null && value !== undefined)
    .map(([key, value]) => `${encodeURIComponent(key)}=${encodeURIComponent(value)}`)
    .join('&')
  return search ? `?${search}` : ''
}

function changeCatalogKind(kind) {
  catalogKind.value = kind
  resetCatalogForm()
  loadTab(true)
}

function resetCatalogForm() {
  Object.assign(catalogForm, {
    id: '', name: '', code: '', courseNo: '', departmentId: '', majorId: '',
    classNumber: '', status: 1, sort: 0
  })
}

function editCatalog(item) {
  Object.assign(catalogForm, {
    id: item.id,
    name: item.name,
    code: item.code || '',
    courseNo: item.courseNo || '',
    departmentId: item.departmentId || '',
    majorId: item.majorId || '',
    classNumber: item.classNumber || '',
    status: item.status,
    sort: item.sort ?? item.sortOrder
  })
}

async function saveCatalog() {
  if (catalogKind.value === 'CLASS') {
    if (!catalogForm.majorId || !/^\d{1,20}$/.test(catalogForm.classNumber.trim())) {
      return uni.showToast({ title: '请选择专业，并填写数字班级序号', icon: 'none' })
    }
  } else if (!catalogForm.name.trim()) {
    return uni.showToast({ title: '请填写名称', icon: 'none' })
  }
  if (catalogKind.value === 'MAJOR'
      && (!/^(?:\d{4}|\d{6})$/.test(catalogForm.code.trim())
        || !/^\d{6}$/.test(catalogForm.courseNo.trim())
        || !catalogForm.departmentId)) {
    return uni.showToast({ title: '请选择所属学院，并填写专业代码和六位课程号', icon: 'none' })
  }
  busy.value = true
  try {
    const body = catalogKind.value === 'CLASS'
      ? {
          majorId: catalogForm.majorId,
          classNumber: catalogForm.classNumber.trim(),
          status: Number(catalogForm.status),
          sortOrder: Number(catalogForm.sort) || 0
        }
      : { name: catalogForm.name.trim(), status: Number(catalogForm.status), sortOrder: Number(catalogForm.sort) || 0 }
    if (catalogKind.value === 'MAJOR') {
      body.code = catalogForm.code.trim()
      body.courseNo = catalogForm.courseNo.trim()
      body.departmentId = catalogForm.departmentId
    }
    if (catalogForm.id && catalogKind.value === 'CLASS') {
      await api.put(`/admin/major-classes/${encodeURIComponent(catalogForm.id)}`, body)
    } else if (catalogForm.id) {
      await api.put(`/admin/catalog/${catalogKind.value}/${encodeURIComponent(catalogForm.id)}`, body)
    } else if (catalogKind.value === 'CLASS') {
      await api.post('/admin/major-classes', body)
    } else {
      await api.post(`/admin/catalog/${catalogKind.value}`, body)
    }
    resetCatalogForm()
    await loadTab(true)
    uni.showToast({ title: catalogKind.value === 'CLASS' ? '班级已保存' : '目录已保存', icon: 'success' })
  } catch (error) { notifyError(error) }
  finally { busy.value = false }
}

async function reviewQuestion(item, reviewStatus) {
  const reason = String(questionReasons[item.id] || '').trim()
  if (reviewStatus === 'REJECTED' && !reason) return uni.showToast({ title: '驳回时请填写原因', icon: 'none' })
  try {
    await api.post(`/admin/questions/${encodeURIComponent(item.id)}/review`, { reviewStatus, reviewReason: reason || null })
    questions.value = questions.value.filter(question => question.id !== item.id)
    questionTotal.value = Math.max(0, questionTotal.value - 1)
  } catch (error) { notifyError(error) }
}

async function updateFeedback(item, status) {
  const reply = String(feedbackReplies[item.id] || '').trim()
  if (status === 'REPLIED' && !reply) return uni.showToast({ title: '填写回复后才能标记已回复', icon: 'none' })
  try {
    await api.put(`/admin/feedback/${encodeURIComponent(item.id)}`, { status, reply: reply || null })
    item.status = status
    item.reply = reply || null
    uni.showToast({ title: '反馈状态已更新', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function resolveReport(item, resolutionAction) {
  const title = resolutionAction === 'REMOVE_CONTENT' ? '移除被举报内容' : '驳回举报'
  const confirmed = await new Promise(resolve => uni.showModal({
    title,
    content: `确认处理举报 ${item.id}？`,
    success: result => resolve(result.confirm),
    fail: () => resolve(false)
  }))
  if (!confirmed) return
  try {
    await api.post(`/admin/content-reports/${encodeURIComponent(item.id)}/resolve`, {
      resolutionAction,
      resolutionReason: ''
    })
    item.status = resolutionAction === 'DISMISS' ? 'DISMISSED' : 'RESOLVED'
  } catch (error) { notifyError(error) }
}

function closeActivity(item) {
  closingActivityId.value = item.id
  activityCloseReason.value = ''
}

async function confirmCloseActivity(item) {
  const reason = activityCloseReason.value.trim()
  if (!reason) return uni.showToast({ title: '请填写结束原因', icon: 'none' })
  try {
    await api.post(`/admin/activities/${encodeURIComponent(item.type)}/${encodeURIComponent(item.id)}/close`, { reason })
    item.status = item.type === 'QUIZ' ? 'ENDED' : 'CLOSED'
    item.closeReason = reason
    closingActivityId.value = ''
    activityCloseReason.value = ''
  } catch (error) { notifyError(error) }
}

async function saveStoragePolicy() {
  const maxFileBytes = Number(storagePolicy.maxFileBytes)
  const retentionDays = storagePolicy.retentionDays === '' ? null : Number(storagePolicy.retentionDays)
  if (!Number.isFinite(maxFileBytes) || maxFileBytes < 1 || maxFileBytes > 1073741824
      || (retentionDays !== null && (!Number.isInteger(retentionDays) || retentionDays < 1 || retentionDays > 3650))) {
    return uni.showToast({ title: '请检查文件大小和保留天数', icon: 'none' })
  }
  const allowedExtensions = storagePolicy.allowedExtensionsText
    .split(',').map(extension => extension.trim().replace(/^\./, '').toLowerCase()).filter(Boolean)
  if (allowedExtensions.some(extension => !/^[a-z0-9]{1,10}$/.test(extension))) {
    return uni.showToast({ title: '文件扩展名只能使用字母和数字', icon: 'none' })
  }
  try {
    await api.put('/admin/storage-policy', { maxFileBytes, allowedExtensions, retentionDays })
    uni.showToast({ title: '存储策略已保存', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function saveSettings() {
  const defaultActivityMinutes = Number(settings.defaultActivityMinutes)
  const reminderMinutesBefore = Number(settings.reminderMinutesBefore)
  if (!Number.isInteger(defaultActivityMinutes) || defaultActivityMinutes < 1 || defaultActivityMinutes > 10080
      || !Number.isInteger(reminderMinutesBefore) || reminderMinutesBefore < 0 || reminderMinutesBefore > 10080) {
    return uni.showToast({ title: '请检查活动时长和提醒时间', icon: 'none' })
  }
  try {
    await api.put('/admin/settings', { defaultActivityMinutes, reminderMinutesBefore })
    uni.showToast({ title: '系统设置已保存', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function saveBackupPolicy() {
  const retentionCount = Number(backupPolicy.retentionCount)
  if (!Number.isInteger(retentionCount) || retentionCount < 1 || retentionCount > 100
      || !backupPolicy.cron.trim() || backupPolicy.cron.trim().length > 100) {
    return uni.showToast({ title: '请检查备份计划和保留份数', icon: 'none' })
  }
  try {
    await api.put('/admin/backup-policy', {
      enabled: Boolean(backupPolicy.enabled),
      cron: backupPolicy.cron.trim(),
      retentionCount
    })
    uni.showToast({ title: '自动备份策略已保存', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function createBackup() {
  const confirmed = await new Promise(resolve => uni.showModal({
    title: '立即备份',
    content: '将创建包含数据库和课程资料的完整备份，是否继续？',
    success: result => resolve(result.confirm),
    fail: () => resolve(false)
  }))
  if (!confirmed) return
  try {
    const result = await api.post('/admin/backups')
    operationStates.value.unshift({
      id: result.id,
      type: 'BACKUP',
      status: result.status,
      message: '备份任务已排队'
    })
    await loadPage(backupPage, '/admin/backups', {}, true)
    uni.showToast({ title: '备份任务已开始', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function restoreBackup(backup) {
  const expected = `RESTORE ${backup.id}`
  const response = await new Promise(resolve => uni.showModal({
    title: '恢复数据库与资料',
    content: `此操作会覆盖当前数据库和课程资料。请先安排低峰期维护并通知用户，再输入：${expected}`,
    editable: true,
    placeholderText: expected,
    success: resolve,
    fail: () => resolve({ confirm: false })
  }))
  if (!response.confirm) return
  if (response.content !== expected) {
    return uni.showToast({ title: `请输入 ${expected} 以确认恢复`, icon: 'none' })
  }
  try {
    const operation = await api.post(`/admin/backups/${encodeURIComponent(backup.id)}/restore`, {
      confirmation: response.content
    })
    operationStates.value.unshift({
      id: operation.operationId,
      type: 'RESTORE',
      status: operation.status,
      message: '恢复任务已排队'
    })
    uni.showToast({ title: '恢复任务已排队，请等待完成', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function refreshOperation(operation) {
  try {
    const current = await api.get(`/admin/operations/${encodeURIComponent(operation.id)}`)
    Object.assign(operation, current)
    if (operation.type === 'BACKUP') await loadPage(backupPage, '/admin/backups', {}, true)
  } catch (error) { notifyError(error) }
}

function loadMore() {
  loadTab(false)
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell admin-tools-page">
    <view class="eyebrow">CLASSCORE · CONTROL ROOM</view>
    <text class="display-title">让每项管理，都有依据。</text>
    <scroll-view class="tool-tabs" scroll-x>
      <text v-for="tab in tabs" :key="tab.id" :data-testid="`admin-tool-${tab.id}`" :class="{ active: activeTab === tab.id }" @tap="selectTab(tab.id)">{{ tab.label }}</text>
    </scroll-view>

    <template v-if="activeTab === 'statistics'">
      <view class="surface tool-card">
        <text class="section-title">平台概览</text>
        <view class="filter-row">
          <input v-model="statisticsFilter.semester" class="form-input" placeholder="学期（可选）" />
          <input v-model="statisticsFilter.departmentId" class="form-input" placeholder="院系 ID（可选）" />
        </view>
        <button class="secondary-button" @tap="loadTab(true)">更新统计</button>
      </view>
      <view v-if="overview" class="stat-grid">
        <view class="surface stat-card"><text>课程</text><strong>{{ overview.courseCount ?? 0 }}</strong></view>
        <view class="surface stat-card"><text>活动</text><strong>{{ overview.activityCount ?? 0 }}</strong></view>
        <view class="surface stat-card"><text>参与人次</text><strong>{{ overview.participantCount ?? 0 }}</strong></view>
        <view class="surface stat-card"><text>参与率</text><strong>{{ overview.participationRate ?? 0 }}%</strong></view>
      </view>
      <view v-if="overview?.breakdown?.length" class="surface tool-card">
        <text class="section-title">院系与学期统计</text>
        <view v-for="item in overview.breakdown" :key="`${item.departmentId || 'none'}-${item.semester || 'none'}`" class="record-row">
          <view class="record-main">
            <strong>{{ item.departmentId || '未设置院系' }} · {{ item.semester || '未设置学期' }}</strong>
            <text>课程 {{ item.courseCount }} · 活动 {{ item.activityCount }} · 参与人数 {{ item.participantCount }}</text>
          </view>
          <text class="muted">{{ item.participationRate }}%</text>
        </view>
      </view>
    </template>

    <template v-else-if="activeTab === 'catalog'">
      <view class="surface tool-card">
        <text class="section-title">学院、专业与班级目录</text>
        <text class="muted">先创建学院，再为学院添加专业；创建班级时选择所属专业。</text>
      </view>
      <view class="kind-tabs">
        <text data-testid="admin-catalog-DEPARTMENT" :class="{ active: catalogKind === 'DEPARTMENT' }" @tap="changeCatalogKind('DEPARTMENT')">学院</text>
        <text data-testid="admin-catalog-TITLE" :class="{ active: catalogKind === 'TITLE' }" @tap="changeCatalogKind('TITLE')">职称</text>
        <text data-testid="admin-catalog-SEMESTER" :class="{ active: catalogKind === 'SEMESTER' }" @tap="changeCatalogKind('SEMESTER')">学期</text>
        <text data-testid="admin-catalog-CATEGORY" :class="{ active: catalogKind === 'CATEGORY' }" @tap="changeCatalogKind('CATEGORY')">课程分类</text>
        <text data-testid="admin-catalog-ASSESSMENT_METHOD" :class="{ active: catalogKind === 'ASSESSMENT_METHOD' }" @tap="changeCatalogKind('ASSESSMENT_METHOD')">考核方式</text>
        <text data-testid="admin-catalog-ANNOUNCEMENT_TYPE" :class="{ active: catalogKind === 'ANNOUNCEMENT_TYPE' }" @tap="changeCatalogKind('ANNOUNCEMENT_TYPE')">公告类型</text>
        <text data-testid="admin-catalog-MAJOR" :class="{ active: catalogKind === 'MAJOR' }" @tap="changeCatalogKind('MAJOR')">专业</text>
        <text data-testid="admin-catalog-CLASS" :class="{ active: catalogKind === 'CLASS' }" @tap="changeCatalogKind('CLASS')">班级</text>
      </view>
      <view class="surface tool-card">
        <text class="section-title">{{ catalogForm.id ? (catalogKind === 'CLASS' ? '编辑班级' : '编辑目录项') : (catalogKind === 'CLASS' ? '新增班级' : '新增目录项') }}</text>
        <input v-if="catalogKind !== 'CLASS'" v-model="catalogForm.name" data-testid="catalog-name" class="form-input" placeholder="名称" maxlength="100" />
        <template v-if="catalogKind === 'MAJOR'">
          <SelectField
            test-id="catalog-department"
            :model-value="catalogForm.departmentId"
            :options="departments.filter(item => item.status === 1)"
            placeholder="选择所属学院"
            @change="catalogForm.departmentId = $event"
          />
          <input v-model="catalogForm.code" data-testid="catalog-major-code" class="form-input" placeholder="研究生专业代码（4 位或 6 位）" maxlength="6" />
          <input v-model="catalogForm.courseNo" data-testid="catalog-course-number" class="form-input" placeholder="六位课程号（4 位专业代码后补 00）" maxlength="6" />
        </template>
        <template v-if="catalogKind === 'CLASS'">
          <SelectField
            test-id="catalog-major"
            :model-value="catalogForm.majorId"
            :options="majors.filter(item => item.status === 1)"
            placeholder="选择所属专业"
            @change="catalogForm.majorId = $event"
          />
          <input v-model="catalogForm.classNumber" data-testid="catalog-class-number" class="form-input" type="number" placeholder="班级序号，例如 03" maxlength="20" />
        </template>
        <view class="filter-row">
          <picker :range="['启用', '停用']" @change="catalogForm.status = Number($event.detail.value) === 0 ? 1 : 0">
            <view class="form-input picker-value">状态：{{ catalogForm.status === 1 ? '启用' : '停用' }}⌄</view>
          </picker>
          <input v-model.number="catalogForm.sort" data-testid="catalog-sort" class="form-input" type="number" placeholder="排序（数值越小越靠前）" />
        </view>
        <view class="form-actions">
          <button v-if="catalogForm.id" class="secondary-button" @tap="resetCatalogForm">取消</button>
          <button data-testid="catalog-save" class="primary-button" :loading="busy" @tap="saveCatalog">保存</button>
        </view>
      </view>
      <view v-for="item in catalogItems" :key="item.id" class="surface tool-row">
        <view>
          <text class="row-title">{{ catalogKind === 'CLASS' ? `${item.classNumber}班` : item.name }}</text>
          <text class="muted">
            <template v-if="catalogKind === 'MAJOR'">{{ item.departmentName || '待归属学院' }} · 课程号 {{ item.courseNo }} · 考研代码 {{ item.code }} · </template>
            <template v-if="catalogKind === 'CLASS'">{{ item.majorName }} · {{ item.classNumber }}班 · </template>
            排序 {{ item.sort ?? item.sortOrder }} · {{ item.status === 1 ? '启用' : '停用' }}
          </text>
        </view>
        <text class="action-link" @tap="editCatalog(item)">编辑</text>
      </view>
      <view v-if="!catalogItems.length" class="surface empty">还没有目录项。</view>
    </template>

    <template v-else-if="activeTab === 'questions'">
      <picker :range="['PENDING', 'APPROVED', 'REJECTED']" @change="questionFilter.status = ['PENDING', 'APPROVED', 'REJECTED'][Number($event.detail.value)]; loadTab(true)">
        <view class="surface filter-chip">题目状态：{{ questionFilter.status }}⌄</view>
      </picker>
      <view v-for="item in questions" :key="item.id" data-testid="shared-question-card" class="surface tool-card">
        <view class="row-between"><text class="row-title">{{ item.type }} · {{ item.reviewStatus }}</text><text class="muted">提交者 {{ item.ownerId }}</text></view>
        <text class="body-copy">{{ item.stem }}</text>
        <text v-for="option in item.options || []" :key="option.id" class="muted">{{ option.id }}. {{ option.content }}</text>
        <text class="muted">参考答案：{{ (item.answer || []).join(', ') }}</text>
        <textarea v-if="item.reviewStatus === 'PENDING'" v-model="questionReasons[item.id]" data-testid="shared-question-reason" class="text-area" placeholder="驳回原因（驳回时必填）" maxlength="500" />
        <view v-if="item.reviewStatus === 'PENDING'" class="form-actions">
          <button data-testid="shared-question-reject" class="secondary-button" @tap="reviewQuestion(item, 'REJECTED')">驳回</button>
          <button data-testid="shared-question-approve" class="primary-button" @tap="reviewQuestion(item, 'APPROVED')">通过</button>
        </view>
      </view>
      <view v-if="!questions.length" class="surface empty">没有符合条件的共享题目。</view>
      <view class="pagination-control">
        <button v-if="questionHasMore" class="secondary-button" :loading="questionLoading" @tap="loadMore">加载更多</button>
        <text v-else>已显示 {{ questions.length }} / {{ questionTotal }} 条</text>
      </view>
    </template>

    <template v-else-if="activeTab === 'feedback'">
      <view class="filter-row">
        <picker :range="['PENDING', 'IN_PROGRESS', 'REPLIED', 'CLOSED']" @change="feedbackFilter.status = ['PENDING', 'IN_PROGRESS', 'REPLIED', 'CLOSED'][Number($event.detail.value)]; loadTab(true)">
          <view class="surface filter-chip">状态：{{ feedbackFilter.status }}⌄</view>
        </picker>
        <input v-model="feedbackFilter.category" class="form-input" placeholder="类别筛选（可选）" confirm-type="search" @confirm="loadTab(true)" />
      </view>
      <view v-for="item in feedback" :key="item.id" data-testid="admin-feedback-card" class="surface tool-card">
        <view class="row-between"><text class="row-title">{{ item.category }} · {{ item.status }}</text><text class="muted">{{ item.createdAt }}</text></view>
        <text class="body-copy">{{ item.content }}</text>
        <textarea v-model="feedbackReplies[item.id]" data-testid="admin-feedback-reply" class="text-area" :placeholder="item.reply || '填写处理回复'" maxlength="10000" />
        <view class="form-actions">
          <button data-testid="admin-feedback-progress" class="secondary-button" @tap="updateFeedback(item, 'IN_PROGRESS')">处理中</button>
          <button data-testid="admin-feedback-complete" class="primary-button" @tap="updateFeedback(item, 'REPLIED')">回复并完成</button>
          <button data-testid="admin-feedback-close" class="secondary-button" @tap="updateFeedback(item, 'CLOSED')">关闭</button>
        </view>
      </view>
      <view v-if="!feedback.length" class="surface empty">没有符合条件的反馈。</view>
      <view class="pagination-control">
        <button v-if="feedbackHasMore" class="secondary-button" :loading="feedbackLoading" @tap="loadMore">加载更多</button>
        <text v-else>已显示 {{ feedback.length }} / {{ feedbackTotal }} 条</text>
      </view>
    </template>

    <template v-else-if="activeTab === 'reports'">
      <view v-for="item in reports" :key="item.id" data-testid="admin-report-card" class="surface tool-card">
        <view class="row-between"><text class="row-title">{{ item.targetType }} · {{ item.status }}</text><text class="muted">{{ item.createdAt }}</text></view>
        <text class="body-copy">举报原因：{{ item.reason }}</text>
        <text class="muted">目标：{{ item.targetId }}</text>
        <text v-if="item.context" class="report-context">{{ item.context }}</text>
        <view v-if="item.status === 'PENDING'" class="form-actions">
          <button data-testid="admin-report-dismiss" class="secondary-button" @tap="resolveReport(item, 'DISMISS')">驳回举报</button>
          <button data-testid="admin-report-remove" class="primary-button" @tap="resolveReport(item, 'REMOVE_CONTENT')">移除内容</button>
        </view>
      </view>
      <view v-if="!reports.length" class="surface empty">目前没有内容举报。</view>
      <view class="pagination-control">
        <button v-if="reportHasMore" class="secondary-button" :loading="reportLoading" @tap="loadMore">加载更多</button>
        <text v-else>已显示 {{ reports.length }} / {{ reportTotal }} 条</text>
      </view>
    </template>

    <template v-else-if="activeTab === 'activities'">
      <view class="filter-row">
        <picker :range="['全部', 'DISCUSSION', 'VOTE', 'QUIZ']" @change="activityFilter.type = ['', 'DISCUSSION', 'VOTE', 'QUIZ'][Number($event.detail.value)]; loadTab(true)">
          <view class="surface filter-chip">类型：{{ activityFilter.type || '全部' }}⌄</view>
        </picker>
        <picker :range="['全部', 'PUBLISHED', 'OPEN', 'IN_PROGRESS', 'CLOSED', 'ENDED']" @change="activityFilter.status = ['', 'PUBLISHED', 'OPEN', 'IN_PROGRESS', 'CLOSED', 'ENDED'][Number($event.detail.value)]; loadTab(true)">
          <view class="surface filter-chip">状态：{{ activityFilter.status || '全部' }}⌄</view>
        </picker>
      </view>
      <view v-for="item in activities" :key="`${item.type}-${item.id}`" data-testid="admin-activity-row" class="surface tool-row">
        <view class="activity-copy"><text class="row-title">{{ item.title }}</text><text class="muted">{{ item.type }} · {{ item.status }} · {{ item.courseId }}</text></view>
        <text v-if="item.closeReason" class="muted">{{ item.closeReason }}</text>
        <text v-if="['PUBLISHED', 'OPEN', 'IN_PROGRESS'].includes(item.status) && closingActivityId !== item.id" data-testid="admin-activity-close-open" class="action-link" @tap="closeActivity(item)">结束</text>
        <view v-if="closingActivityId === item.id" class="activity-close-form">
          <input v-model="activityCloseReason" data-testid="admin-activity-close-reason" class="form-input" placeholder="填写提前结束原因" />
          <button class="secondary-button" @tap="closingActivityId = ''; activityCloseReason = ''">取消</button>
          <button data-testid="admin-activity-close-confirm" class="primary-button" @tap="confirmCloseActivity(item)">确认结束</button>
        </view>
      </view>
      <view v-if="!activities.length" class="surface empty">没有符合条件的活动。</view>
      <view class="pagination-control">
        <button v-if="activityHasMore" class="secondary-button" :loading="activityLoading" @tap="loadMore">加载更多</button>
        <text v-else>已显示 {{ activities.length }} / {{ activityTotal }} 条</text>
      </view>
    </template>

    <template v-else-if="activeTab === 'storage'">
      <view class="surface tool-card">
        <text class="section-title">资料存储策略</text>
        <text class="muted">文件大小上限（字节，最大 1 GiB）</text>
        <input v-model.number="storagePolicy.maxFileBytes" data-testid="storage-max-file-bytes" class="form-input" type="number" />
        <text class="muted">允许的扩展名，逗号分隔；留空表示不按扩展名限制</text>
        <input v-model="storagePolicy.allowedExtensionsText" data-testid="storage-extensions" class="form-input" placeholder="例如 pdf, docx, png" />
        <text class="muted">保留天数，留空表示不按天清理</text>
        <input v-model="storagePolicy.retentionDays" data-testid="storage-retention-days" class="form-input" type="number" placeholder="可选" />
        <button data-testid="storage-policy-save" class="primary-button" @tap="saveStoragePolicy">保存存储策略</button>
      </view>
    </template>

    <template v-else-if="activeTab === 'backups'">
      <view class="surface tool-card">
        <text class="section-title">自动备份</text>
        <label class="setting-toggle">
          <switch :checked="backupPolicy.enabled" color="#576470" @change="backupPolicy.enabled = $event.detail.value" />
          <text>启用自动备份</text>
        </label>
        <text class="muted">Spring 六字段 Cron，按服务器时区执行</text>
        <input v-model="backupPolicy.cron" data-testid="backup-cron" class="form-input" placeholder="例如 0 0 2 * * *" maxlength="100" />
        <text class="muted">保留最近备份数量（1–100）</text>
        <input v-model.number="backupPolicy.retentionCount" data-testid="backup-retention" class="form-input" type="number" />
        <button data-testid="backup-policy-save" class="secondary-button" @tap="saveBackupPolicy">保存自动备份策略</button>
      </view>
      <view class="surface tool-card maintenance-notice">
        <text class="section-title">恢复维护提醒</text>
        <text class="body-copy">恢复会覆盖当前数据库和课程资料。请先安排低峰期维护并通知用户；恢复完成前不要操作系统数据。系统会在此处显示任务状态。</text>
      </view>
      <button data-testid="backup-create" class="primary-button backup-create" @tap="createBackup">立即创建完整备份</button>
      <view v-for="item in backups" :key="item.id" data-testid="admin-backup-row" class="surface tool-card backup-row">
        <view class="row-between"><text class="row-title">备份 {{ item.id }}</text><text class="muted">{{ item.status }}</text></view>
        <text class="muted">创建：{{ item.createdAt || '—' }} · 完成：{{ item.completedAt || '—' }}</text>
        <button data-testid="backup-refresh" class="secondary-button" @tap="refreshOperation({ id: item.id, type: 'BACKUP' })">刷新状态</button>
        <button v-if="item.status === 'SUCCEEDED'" data-testid="backup-restore" class="danger-button" @tap="restoreBackup(item)">恢复此备份</button>
      </view>
      <view v-if="!backups.length" class="surface empty">尚无备份记录。</view>
      <view class="pagination-control">
        <button v-if="backupHasMore" class="secondary-button" :loading="backupLoading" @tap="loadMore">加载更多备份</button>
        <text v-else>已显示 {{ backups.length }} / {{ backupTotal }} 条</text>
      </view>
      <view v-for="operation in operationStates" :key="operation.id" class="surface tool-card operation-row">
        <view class="row-between"><text class="row-title">{{ operation.type === 'RESTORE' ? '恢复任务' : '备份任务' }} · {{ operation.status }}</text><text class="action-link" @tap="refreshOperation(operation)">刷新</text></view>
        <text class="muted">{{ operation.message || operation.id }}</text>
      </view>
    </template>

    <template v-else-if="activeTab === 'grade-corrections'">
      <view class="surface tool-card">
        <text class="section-title">已公布成绩</text>
        <text class="body-copy">仅列出已公布且完成批改的作答。选择后填写依据，任课教师必须按申请核验并提交逐题更正。</text>
        <view
          v-for="item in correctionCandidates"
          :key="item.attemptId"
          data-testid="grade-correction-candidate"
          :class="['correction-candidate', { selected: selectedCorrectionCandidate?.attemptId === item.attemptId }]"
          @tap="selectedCorrectionCandidate = item"
        >
          <view class="row-between"><text class="row-title">{{ item.quizTitle }} · {{ item.studentName || item.studentId }}</text><text class="muted">{{ item.totalScore }} 分</text></view>
          <text class="muted">{{ item.courseId }} · 第 {{ item.attemptNo || '—' }} 次作答</text>
        </view>
        <view v-if="selectedCorrectionCandidate" class="correction-form">
          <text class="muted">更正原因（至少 5 个字符）</text>
          <textarea v-model="correctionReason" data-testid="grade-correction-reason" class="text-area" maxlength="1000" placeholder="说明成绩更正的依据与原因" />
          <button data-testid="grade-correction-submit" class="primary-button" @tap="createGradeCorrectionRequest">通知任课教师</button>
        </view>
        <view v-if="!correctionCandidates.length" class="empty">没有可申请更正的已公布成绩。</view>
        <button v-if="correctionCandidateHasMore" class="secondary-button" :loading="correctionCandidateLoading" @tap="loadPage(correctionCandidatePage, '/admin/grade-corrections/eligible-attempts', {}, false)">加载更多成绩</button>
      </view>
      <view class="surface tool-card">
        <text class="section-title">更正申请记录</text>
        <view v-for="item in correctionRequests" :key="item.id" class="correction-request">
          <view class="row-between"><text class="row-title">{{ item.quizTitle }} · {{ item.studentName || item.studentId }}</text><text class="muted">{{ item.status }}</text></view>
          <text class="body-copy">{{ item.reason }}</text>
          <text class="muted">发起 {{ item.createdAt }} · 任课教师 {{ item.teacherId }}</text>
          <text v-if="item.completedAt" class="muted">完成 {{ item.completedAt }} · 操作人 {{ item.completedByTeacherId }}</text>
          <button class="secondary-button" @tap="showCorrectionItems(item)">查看更正明细</button>
        </view>
        <view v-if="!correctionRequests.length" class="empty">尚无更正申请。</view>
        <button v-if="correctionRequestHasMore" class="secondary-button" :loading="correctionRequestLoading" @tap="loadPage(correctionRequestPage, '/admin/grade-corrections', {}, false)">加载更多申请</button>
      </view>
    </template>

    <template v-else-if="activeTab === 'settings'">
      <view class="surface tool-card">
        <text class="section-title">平台默认设置</text>
        <text class="muted">活动默认时长（分钟，1–10080）</text>
        <input v-model="settings.defaultActivityMinutes" data-testid="settings-default-activity-minutes" class="form-input" type="number" />
        <text class="muted">开始前提醒（分钟，0–10080）</text>
        <input v-model="settings.reminderMinutesBefore" data-testid="settings-reminder-minutes" class="form-input" type="number" />
        <button data-testid="settings-save" class="primary-button" @tap="saveSettings">保存设置</button>
      </view>
    </template>

    <template v-else>
      <view class="surface tool-card">
        <text class="section-title">审计筛选</text>
        <input v-model="auditFilter.userId" data-testid="audit-user-id" class="form-input" placeholder="用户 ID（可选）" />
        <input v-model="auditFilter.type" data-testid="audit-operation-type" class="form-input" placeholder="操作类型（可选）" />
        <input v-model="auditFilter.from" data-testid="audit-start-time" class="form-input" placeholder="起始时间 ISO，例如 2026-01-01T00:00:00" />
        <input v-model="auditFilter.to" data-testid="audit-end-time" class="form-input" placeholder="结束时间 ISO（可选）" />
        <button data-testid="audit-filter-submit" class="secondary-button" @tap="loadTab(true)">筛选日志</button>
      </view>
      <view v-for="item in auditLogs" :key="item.id" data-testid="audit-log-row" class="surface tool-card audit-card">
        <view class="row-between"><text class="row-title">{{ item.type }}</text><text class="muted">{{ item.createdAt }}</text></view>
        <text class="muted">用户 {{ item.userId }} · {{ item.result }}</text>
        <text class="muted">{{ item.targetType }} / {{ item.targetId }}</text>
      </view>
      <view v-if="!auditLogs.length" class="surface empty">没有符合条件的审计记录。</view>
      <view class="pagination-control">
        <button v-if="auditHasMore" class="secondary-button" :loading="auditLoading" @tap="loadMore">加载更多</button>
        <text v-else>已显示 {{ auditLogs.length }} / {{ auditTotal }} 条</text>
      </view>
    </template>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.admin-tools-page { padding-top: 42rpx; }
.tool-tabs, .kind-tabs { display: flex; gap: 20rpx; overflow-x: auto; margin: 20rpx 0; border-bottom: 1rpx solid #dce2e8; white-space: nowrap; }
.tool-tabs text, .kind-tabs text { padding: 12rpx 2rpx; color: #93979b; font-size: 19rpx; }
.tool-tabs .active, .kind-tabs .active { border-bottom: 4rpx solid var(--secondary); color: var(--brand); font-weight: 600; }
.tool-card { margin-bottom: 13rpx; padding: 19rpx; }
.tool-row { display: flex; align-items: center; justify-content: space-between; gap: 14rpx; margin-bottom: 11rpx; padding: 17rpx; }
.row-title { display: block; color: #393f44; font-size: 21rpx; font-weight: 600; }
.section-title { display: block; margin-bottom: 13rpx; color: var(--brand); font: 500 24rpx Georgia, serif; }
.body-copy { display: block; margin: 12rpx 0; color: #686c6f; font-size: 19rpx; line-height: 1.5; }
.muted { display: block; margin-top: 6rpx; color: #909497; font-size: 16rpx; }
.action-link { color: var(--secondary); font-size: 18rpx; }
.filter-row, .form-actions { display: flex; align-items: center; gap: 10rpx; }
.filter-row > .form-input, .filter-row > picker, .form-actions button { min-width: 0; flex: 1; }
.filter-row .form-input { padding: 0 12rpx; font-size: 17rpx; }
.form-actions button { min-height: 62rpx; font-size: 17rpx; }
.picker-value, .filter-chip { display: flex; align-items: center; min-height: 72rpx; margin: 10rpx 0; padding: 0 16rpx; color: #6e7276; font-size: 18rpx; }
.filter-chip { margin-bottom: 12rpx; }
.text-area { width: auto; min-height: 96rpx; margin: 10rpx 0; padding: 13rpx; border: 1rpx solid #dde2e6; border-radius: 12rpx; background: #f8fafb; font-size: 18rpx; }
.empty { padding: 34rpx; color: #8d9195; text-align: center; }
.stat-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12rpx; }
.stat-card { display: flex; flex-direction: column; padding: 20rpx; color: #818589; font-size: 18rpx; }
.stat-card strong { margin-top: 8rpx; color: var(--brand); font: 500 30rpx Georgia, serif; }
.report-context { display: block; margin-top: 10rpx; padding: 12rpx; border-radius: 10rpx; background: #edf0f3; color: #686c6f; font-size: 17rpx; }
.setting-toggle { display: flex; align-items: center; color: #686c6f; font-size: 18rpx; }
.setting-toggle switch { margin-left: -10rpx; transform: scale(.8); }
.maintenance-notice { border-left: 4rpx solid #5e7992; }
.maintenance-notice .body-copy { color: #526a80; }
.backup-create { margin: 14rpx 0; }
.backup-row .secondary-button, .backup-row .danger-button { margin-top: 12rpx; }
.danger-button { min-height: 68rpx; padding: 0 22rpx; border: 1rpx solid #64819c; border-radius: 10rpx; background: #f9fafb; color: #556e85; font-size: 19rpx; }
.operation-row { border-left: 4rpx solid #68737d; }
.activity-copy { min-width: 0; flex: 1; }
.audit-card .muted { overflow-wrap: anywhere; }
.correction-candidate, .correction-request { margin-top: 12rpx; padding: 15rpx; border: 1rpx solid #e0e4e8; border-radius: 12rpx; }
.correction-candidate.selected { border-color: #576470; background: #eff2f5; }
.correction-form { margin-top: 14rpx; }
.correction-form .text-area { width: auto; min-height: 120rpx; }
.correction-request .secondary-button { margin-top: 10rpx; }
</style>
