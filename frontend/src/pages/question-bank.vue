<script setup>
import { onLoad, onShow, onUnload } from '@dcloudio/uni-app'
import { computed, nextTick, reactive, ref } from 'vue'
import { api } from '../services/api'
import { reportContent } from '../services/content-report'
import { hasPermission, notifyError, requireSession, userRoles } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'
import { relaunch } from '../services/router'
import SelectField from '../components/SelectField.vue'

const courseId = ref('')
const questionPage = usePagedList()
const paperPage = usePagedList()
const knowledgePoints = ref([])
const knowledgePointParentOptions = computed(() => [
  { id: '', name: '设为顶级知识点' },
  ...knowledgePoints.value.filter(point => point.id !== editingKnowledgePointId.value)
])
const questions = questionPage.items
const questionHasMore = questionPage.hasMore
const questionLoading = questionPage.loading
const questionTotal = questionPage.total
const papers = paperPage.items
const paperHasMore = paperPage.hasMore
const paperLoading = paperPage.loading
const paperTotal = paperPage.total
const activeTab = ref('questions')
const creating = ref(false)
const saving = ref(false)
const editingQuestionId = ref('')
const paperName = ref('')
const editingPaperId = ref('')
const selectedQuestions = ref([])
const scores = ref({})
const selectedKnowledgePointIds = ref([])
const knowledgePointName = ref('')
const knowledgePointParentId = ref('')
const editingKnowledgePointId = ref('')
const questionTypeFilter = ref('')
const questionKnowledgePointFilter = ref('')
const aiOpen = ref(false)
const aiLoading = ref(false)
const aiResult = ref(null)
const aiTask = ref(null)
const aiTaskConnectionLost = ref(false)
const aiForm = reactive({ topic: '', type: 'SINGLE', count: 3, difficulty: '中等' })
const form = reactive({ type: 'SINGLE', stem: '', optionsText: '', answerText: 'A', analysis: '' })
let aiTaskPollTimer = null
const generatedQuestions = computed(() => {
  if (!aiResult.value?.answer) return []
  try {
    const parsed = parseAiQuestions(aiResult.value.answer)
    return Array.isArray(parsed) ? parsed : [parsed]
  } catch {
    return []
  }
})
const aiTaskMessage = computed(() => {
  if (!aiTask.value) return ''
  if (aiTask.value.status === 'PENDING') return '任务已提交，正在等待 AI 开始出题。'
  if (aiTask.value.status === 'RUNNING') {
    const connectionStatus = aiTaskConnectionLost.value ? '暂时无法获取最新进度，' : ''
    return `${connectionStatus}AI 正在出题中，请稍等。已生成 ${aiTask.value.generatedCount} / ${aiTask.value.requestedCount} 道；即使离开页面，服务器也会继续完成任务。`
  }
  if (aiTask.value.status === 'FAILED') return `本次生成未能完成：${aiTask.value.errorMessage || '请稍后重试。'}`
  return `已完成 ${aiTask.value.generatedCount} 道题目。`
})
const canManage = computed(() => {
  const roles = userRoles()
  return roles.includes('admin')
    || (roles.includes('teacher')
      && hasPermission('menu.question-bank')
      && hasPermission('question-bank.manage'))
})
const canSubmitReview = computed(() => canManage.value && !userRoles().includes('admin'))
const canGenerateAi = computed(() => userRoles().includes('teacher')
  && !userRoles().includes('admin')
  && hasPermission('menu.ai')
  && hasPermission('ai.teach'))

onLoad(options => {
  if (!canManage.value) {
    uni.showToast({ title: '题库和试卷仅对教师开放', icon: 'none' })
    setTimeout(() => relaunch('courses'), 500)
    return
  }
  courseId.value = options.courseId || ''
  loadKnowledgePoints()
})
onShow(() => {
  load()
  resumeAiQuestionTask()
})
onUnload(stopAiQuestionTaskPolling)

async function load(reset = true) {
  if (!requireSession() || !canManage.value) return
  try {
    await questionPage.load((pageNum, pageSize) => api.get(pagedUrl('/questions', pageNum, pageSize, {
      courseId: courseId.value,
      type: questionTypeFilter.value,
      knowledgePointId: questionKnowledgePointFilter.value
    })), reset)
  } catch (error) { notifyError(error) }
}

async function loadKnowledgePoints() {
  if (!courseId.value) return
  try {
    const result = await api.get(`/courses/${encodeURIComponent(courseId.value)}/knowledge-points`)
    knowledgePoints.value = Array.isArray(result) ? result : []
  } catch (error) { notifyError(error) }
}

async function saveKnowledgePoint() {
  const name = knowledgePointName.value.trim()
  if (!name) return uni.showToast({ title: '请填写知识点名称', icon: 'none' })
  try {
    const payload = { name, parentId: knowledgePointParentId.value || null }
    if (editingKnowledgePointId.value) {
      await api.put(`/knowledge-points/${encodeURIComponent(editingKnowledgePointId.value)}`, payload)
    } else {
      await api.post(`/courses/${encodeURIComponent(courseId.value)}/knowledge-points`, payload)
    }
    knowledgePointName.value = ''
    knowledgePointParentId.value = ''
    editingKnowledgePointId.value = ''
    await loadKnowledgePoints()
    uni.showToast({ title: '知识点已保存', icon: 'success' })
  } catch (error) { notifyError(error) }
}

function editKnowledgePoint(point) {
  editingKnowledgePointId.value = point.id
  knowledgePointName.value = point.name
  knowledgePointParentId.value = point.parentId || ''
}

function cancelKnowledgePointEdit() {
  editingKnowledgePointId.value = ''
  knowledgePointName.value = ''
  knowledgePointParentId.value = ''
}

function deleteKnowledgePoint(point) {
  uni.showModal({
    title: '删除知识点',
    content: `确认删除“${point.name}”？已关联题目或子知识点时，系统会拒绝删除。`,
    success: async ({ confirm }) => {
      if (!confirm) return
      try {
        await api.delete(`/knowledge-points/${encodeURIComponent(point.id)}`)
        if (questionKnowledgePointFilter.value === point.id) questionKnowledgePointFilter.value = ''
        selectedKnowledgePointIds.value = selectedKnowledgePointIds.value.filter(id => id !== point.id)
        await Promise.all([loadKnowledgePoints(), load(true)])
      } catch (error) { notifyError(error) }
    }
  })
}

function resetQuestionForm() {
  Object.assign(form, { type: 'SINGLE', stem: '', optionsText: '', answerText: 'A', analysis: '' })
  selectedKnowledgePointIds.value = []
  editingQuestionId.value = ''
  creating.value = false
}

function toggleQuestionForm() {
  if (creating.value) {
    resetQuestionForm()
    return
  }
  creating.value = true
}

async function editQuestion(question) {
  try {
    const detail = await api.get(`/questions/${encodeURIComponent(question.id)}`)
    editingQuestionId.value = detail.id
    const options = detail.options || []
    const answers = detail.type === 'SINGLE' || detail.type === 'MULTIPLE'
      ? (detail.answer || []).map(answerId => {
        const index = options.findIndex(option => option.id === answerId)
        return index < 0 ? answerId : String.fromCharCode(65 + index)
      })
      : (detail.answer || [])
    Object.assign(form, {
      type: detail.type,
      stem: detail.stem,
      optionsText: options.map(option => option.content).join('\n'),
      answerText: answers.join(','),
      analysis: detail.analysis || ''
    })
    selectedKnowledgePointIds.value = detail.knowledgePointIds || []
    creating.value = true
    activeTab.value = 'questions'
    uni.pageScrollTo({ scrollTop: 0, duration: 180 })
  } catch (error) { notifyError(error) }
}

function deleteQuestion(question) {
  uni.showModal({
    title: '删除题目',
    content: '试卷或测验已引用的题目不能删除，确认继续吗？',
    success: async ({ confirm }) => {
      if (!confirm) return
      try {
        await api.delete(`/questions/${encodeURIComponent(question.id)}`)
        selectedQuestions.value = selectedQuestions.value.filter(id => id !== question.id)
        await load(true)
        uni.showToast({ title: '题目已删除', icon: 'success' })
      } catch (error) { notifyError(error) }
    }
  })
}

function optionList() {
  return form.optionsText.split(/\r?\n/).map(line => line.trim()).filter(Boolean)
    .map((content, index) => ({ id: String.fromCharCode(65 + index), content }))
}

async function createQuestion() {
  if (!form.stem.trim()) return uni.showToast({ title: '请填写题干', icon: 'none' })
  if (saving.value) return
  saving.value = true
  try {
    const updating = Boolean(editingQuestionId.value)
    const type = form.type
    const options = ['SINGLE', 'MULTIPLE'].includes(type) ? optionList() : []
    const answer = type === 'TRUE_FALSE'
      ? [form.answerText.toLowerCase()]
      : ['SINGLE', 'MULTIPLE'].includes(type)
        ? form.answerText.split(',').map(value => value.trim()).filter(Boolean)
        : type === 'SUBJECTIVE' && form.answerText.trim()
          ? [form.answerText.trim()]
          : []
    const payload = {
      courseId: editingQuestionId.value ? null : (courseId.value || null),
      type,
      stem: form.stem.trim(),
      options,
      answer,
      analysis: form.analysis.trim() || null,
      knowledgePointIds: selectedKnowledgePointIds.value
    }
    if (editingQuestionId.value) {
      await api.put(`/questions/${encodeURIComponent(editingQuestionId.value)}`, payload)
    } else {
      await api.post('/questions', payload)
    }
    resetQuestionForm()
    await load()
    uni.showToast({ title: updating ? '题目已更新' : '题目已加入题库', icon: 'success' })
  } catch (error) { notifyError(error) }
  finally { saving.value = false }
}

async function submitForReview(question) {
  try {
    await api.post(`/questions/${encodeURIComponent(question.id)}/submit-share-review`)
    await load()
    uni.showToast({ title: '已提交共享题库审核', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function generateWithAi() {
  if (!courseId.value) return uni.showToast({ title: '请从具体课程进入题库后使用 AI', icon: 'none' })
  if (!aiForm.topic.trim() || aiLoading.value) return
  stopAiQuestionTaskPolling()
  aiResult.value = null
  aiTask.value = null
  aiTaskConnectionLost.value = false
  aiLoading.value = true
  try {
    const task = await api.post(`/ai/courses/${encodeURIComponent(courseId.value)}/questions/generate`, {
      topic: aiForm.topic.trim(),
      type: aiForm.type,
      count: Number(aiForm.count) || 3,
      difficulty: aiForm.difficulty,
      includeMaterials: true
    })
    beginAiQuestionTask(task.id)
  } catch (error) { notifyError(error) }
  finally {
    if (!aiTask.value) aiLoading.value = false
  }
}

function beginAiQuestionTask(taskId) {
  if (!taskId) {
    aiLoading.value = false
    return uni.showToast({ title: '服务未返回出题任务编号，请重试', icon: 'none' })
  }
  aiOpen.value = true
  aiTask.value = { id: taskId, status: 'PENDING', requestedCount: Number(aiForm.count) || 3, generatedCount: 0 }
  uni.setStorageSync('aiQuestionGenerationTask', { id: taskId, courseId: courseId.value })
  pollAiQuestionTask(taskId)
}

function resumeAiQuestionTask() {
  const saved = uni.getStorageSync('aiQuestionGenerationTask')
  if (!saved?.id || saved.courseId !== courseId.value) return
  beginAiQuestionTask(saved.id)
}

function stopAiQuestionTaskPolling() {
  if (aiTaskPollTimer) clearTimeout(aiTaskPollTimer)
  aiTaskPollTimer = null
}

function scheduleAiQuestionTaskPoll(taskId) {
  stopAiQuestionTaskPolling()
  aiTaskPollTimer = setTimeout(() => pollAiQuestionTask(taskId), 2500)
}

async function pollAiQuestionTask(taskId) {
  if (aiTask.value?.id !== taskId) return
  try {
    const task = await api.get(`/ai/question-generation-tasks/${encodeURIComponent(taskId)}`)
    if (aiTask.value?.id !== taskId) return
    aiTask.value = task
    aiTaskConnectionLost.value = false
    if (task.answer) {
      aiResult.value = {
        answer: task.answer,
        provider: task.provider,
        materialSources: task.materialSources || []
      }
    }
    if (task.status === 'COMPLETED') {
      aiLoading.value = false
      uni.removeStorageSync('aiQuestionGenerationTask')
      uni.showToast({ title: `已生成 ${task.generatedCount} 道题目`, icon: 'success' })
      return
    }
    if (task.status === 'FAILED') {
      aiLoading.value = false
      uni.removeStorageSync('aiQuestionGenerationTask')
      return
    }
    aiLoading.value = true
    scheduleAiQuestionTaskPoll(taskId)
  } catch {
    if (aiTask.value?.id !== taskId) return
    aiTaskConnectionLost.value = true
    aiLoading.value = true
    scheduleAiQuestionTaskPoll(taskId)
  }
}

function parseAiQuestions(answer) {
  const text = String(answer || '')
    .replace(/<think>[\s\S]*?<\/think>/gi, '')
    .replace(/<think>[\s\S]*$/gi, '')
    .trim()
    .replace(/^```(?:json)?\s*/i, '')
    .replace(/\s*```$/, '')
  try {
    return JSON.parse(text)
  } catch {
    const start = text.indexOf('[')
    const end = text.lastIndexOf(']')
    if (start < 0 || end <= start) throw new Error('invalid')
    return JSON.parse(text.slice(start, end + 1))
  }
}

function optionContent(option) {
  if (typeof option === 'string') {
    return option.replace(/^\s*[A-H][\s.)、:：-]+/i, '').trim()
  }
  if (!option || typeof option !== 'object') return ''
  return String(option.content ?? option.text ?? option.label ?? option.value ?? '').trim()
}

function aiQuestionOptions(question) {
  const source = question.options ?? question.choices ?? question.optionList
  if (Array.isArray(source)) return source.map(optionContent).filter(Boolean)
  if (typeof source === 'string') return source.split(/\r?\n/).map(optionContent).filter(Boolean)
  if (source && typeof source === 'object') {
    return Object.values(source).map(optionContent).filter(Boolean)
  }
  return []
}

async function useAiQuestion(question) {
  if (!question?.stem) {
    uni.showToast({ title: 'AI 返回内容无法自动填入，请重新生成', icon: 'none' })
    return
  }
  const type = question.type || aiForm.type
  const options = aiQuestionOptions(question)
  if (['SINGLE', 'MULTIPLE'].includes(type) && options.length !== 4) {
    uni.showToast({ title: 'AI 未返回完整选项，请重新生成', icon: 'none' })
    return
  }
  Object.assign(form, {
    type,
    stem: question.stem,
    optionsText: options.join('\n'),
    answerText: Array.isArray(question.answer) ? question.answer.join(',') : String(question.answer || ''),
    analysis: question.analysis || ''
  })
  editingQuestionId.value = ''
  creating.value = true
  activeTab.value = 'questions'
  await nextTick()
  uni.pageScrollTo({ selector: '.create-card', duration: 250 })
  uni.showToast({ title: '已填入新建题目表单', icon: 'success' })
}

function copyAiQuestion(question) {
  const options = aiQuestionOptions(question)
  const answer = Array.isArray(question.answer) ? question.answer.join(', ') : String(question.answer || '')
  const text = [
    question.stem,
    ...options.map((option, index) => `${String.fromCharCode(65 + index)}. ${option}`),
    `答案：${answer}`,
    question.analysis ? `解析：${question.analysis}` : ''
  ].filter(Boolean).join('\n')
  uni.setClipboardData({
    data: text,
    success: () => uni.showToast({ title: '题目和选项已复制', icon: 'success' }),
    fail: () => uni.showToast({ title: '复制失败，请检查剪贴板权限', icon: 'none' })
  })
}

function toggleQuestion(question) {
  if (selectedQuestions.value.includes(question.id)) {
    selectedQuestions.value = selectedQuestions.value.filter(id => id !== question.id)
    delete scores.value[question.id]
  } else {
    selectedQuestions.value = [...selectedQuestions.value, question.id]
    scores.value[question.id] = '1'
  }
}

async function createPaper() {
  if (!paperName.value.trim() || !selectedQuestions.value.length) {
    return uni.showToast({ title: '请填写试卷名称并选择题目', icon: 'none' })
  }
  try {
    const updating = Boolean(editingPaperId.value)
    const payload = {
      name: paperName.value.trim(),
      questions: selectedQuestions.value.map(questionId => ({
        questionId,
        score: Number(scores.value[questionId]) || 1
      }))
    }
    if (editingPaperId.value) {
      await api.put(`/papers/${encodeURIComponent(editingPaperId.value)}`, payload)
    } else {
      await api.post('/papers', payload)
    }
    paperName.value = ''
    editingPaperId.value = ''
    selectedQuestions.value = []
    scores.value = {}
    await paperPage.load((pageNum, pageSize) => api.get(pagedUrl('/papers', pageNum, pageSize)), true)
    uni.showToast({ title: updating ? '试卷已更新' : '试卷草稿已创建', icon: 'success' })
    activeTab.value = 'papers'
  } catch (error) { notifyError(error) }
}

async function editPaper(paper) {
  try {
    const detail = await api.get(`/papers/${encodeURIComponent(paper.id)}`)
    editingPaperId.value = detail.id
    paperName.value = detail.name
    selectedQuestions.value = (detail.questions || []).map(item => item.questionId)
    scores.value = Object.fromEntries((detail.questions || []).map(item => [item.questionId, String(item.score)]))
    activeTab.value = 'questions'
    uni.pageScrollTo({ scrollTop: 0, duration: 180 })
  } catch (error) { notifyError(error) }
}

function deletePaper(paper) {
  uni.showModal({
    title: '删除试卷',
    content: '已被测验引用的试卷不能删除，确认继续吗？',
    success: async ({ confirm }) => {
      if (!confirm) return
      try {
        await api.delete(`/papers/${encodeURIComponent(paper.id)}`)
        await paperPage.load((pageNum, pageSize) => api.get(pagedUrl('/papers', pageNum, pageSize)), true)
        uni.showToast({ title: '试卷已删除', icon: 'success' })
      } catch (error) { notifyError(error) }
    }
  })
}

function questionName(questionId) {
  return questions.value.find(question => question.id === questionId)?.stem || `题目 ${questionId.slice(0, 8)}`
}

function canEditQuestion(question) {
  if (userRoles().includes('admin')) return true
  const user = uni.getStorageSync('currentUser') || {}
  return question.ownerId === user.id
}

async function switchTab(tab) {
  activeTab.value = tab
  if (tab === 'papers') {
    try {
      await paperPage.load((pageNum, pageSize) => api.get(pagedUrl('/papers', pageNum, pageSize)), true)
    } catch (error) { notifyError(error) }
  }
}

async function loadMorePapers() {
  try {
    await paperPage.load((pageNum, pageSize) => api.get(pagedUrl('/papers', pageNum, pageSize)))
  } catch (error) { notifyError(error) }
}

function questionType(type) {
  return ({ SINGLE: '单选', MULTIPLE: '多选', TRUE_FALSE: '判断', SUBJECTIVE: '主观题' })[type] || type
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell bank-page">
    <view class="eyebrow">KNOWLEDGE LIBRARY</view>
    <text class="display-title">题目与试卷。</text>
    <view class="tabs">
      <text :class="{ active: activeTab === 'questions' }" @tap="switchTab('questions')">题库</text>
      <text :class="{ active: activeTab === 'papers' }" @tap="switchTab('papers')">试卷</text>
    </view>
    <view v-if="canManage && courseId" class="surface knowledge-card">
      <text class="form-title">课程知识点</text>
      <view class="knowledge-form">
        <input v-model="knowledgePointName" class="form-input" placeholder="知识点名称" maxlength="100" />
        <SelectField
          v-model="knowledgePointParentId"
          :options="knowledgePointParentOptions"
          placeholder="设为顶级知识点"
        />
        <button class="secondary-button" @tap="saveKnowledgePoint">{{ editingKnowledgePointId ? '保存修改' : '添加知识点' }}</button>
        <button v-if="editingKnowledgePointId" class="secondary-button" @tap="cancelKnowledgePointEdit">取消</button>
      </view>
      <view v-if="knowledgePoints.length" class="knowledge-list">
        <view v-for="point in knowledgePoints" :key="point.id" class="knowledge-row">
          <text>{{ point.name }}<text v-if="point.parentId" class="muted"> · 子级</text></text>
          <view class="knowledge-actions">
            <text @tap="editKnowledgePoint(point)">编辑</text>
            <text @tap="deleteKnowledgePoint(point)">删除</text>
          </view>
        </view>
      </view>
      <text v-else class="muted">尚未维护知识点。</text>
    </view>
    <button v-if="canGenerateAi" class="secondary-button ai-toggle" @tap="aiOpen = !aiOpen">{{ aiOpen ? '收起 AI 出题' : 'AI 辅助出题' }}</button>
    <view v-if="aiOpen && canGenerateAi" class="surface ai-card">
      <text class="form-title">AI 辅助出题</text>
      <input v-model="aiForm.topic" class="form-input" placeholder="主题或知识点" maxlength="500" />
      <picker :range="['SINGLE', 'MULTIPLE', 'TRUE_FALSE', 'SUBJECTIVE']" @change="aiForm.type = ['SINGLE', 'MULTIPLE', 'TRUE_FALSE', 'SUBJECTIVE'][Number($event.detail.value)]">
        <view class="form-input picker-value">题型：{{ questionType(aiForm.type) }}</view>
      </picker>
      <view class="ai-grid">
        <input v-model="aiForm.count" class="form-input" type="number" placeholder="数量（1-10）" />
        <picker :range="['简单', '中等', '困难']" @change="aiForm.difficulty = ['简单', '中等', '困难'][Number($event.detail.value)]">
          <view class="form-input picker-value">难度：{{ aiForm.difficulty }}</view>
        </picker>
      </view>
      <button class="primary-button" :loading="aiLoading" :disabled="aiLoading" @tap="generateWithAi">结合课程资料生成</button>
      <text v-if="aiTaskMessage" class="ai-task-message" :class="{ 'ai-task-failed': aiTask?.status === 'FAILED' }">
        {{ aiTaskMessage }}
      </text>
      <view v-if="aiResult && !aiLoading && !generatedQuestions.length" class="ai-output">
        <text>AI 返回内容不完整或格式无法识别。请减少题目数量后重新生成。</text>
      </view>
      <view v-for="(question, index) in generatedQuestions" :key="`${index}-${question.stem}`" class="ai-question">
        <text class="ai-question-title">{{ index + 1 }}. {{ question.stem }}</text>
        <text v-for="(option, optionIndex) in aiQuestionOptions(question)" :key="optionIndex" class="ai-question-option">
          {{ String.fromCharCode(65 + optionIndex) }}. {{ option }}
        </text>
        <text class="ai-question-meta">答案：{{ Array.isArray(question.answer) ? question.answer.join('、') : question.answer }}</text>
        <text v-if="question.analysis" class="ai-question-analysis">解析：{{ question.analysis }}</text>
        <view class="ai-question-actions">
          <button class="secondary-button" @tap="copyAiQuestion(question)">复制题目和选项</button>
          <button class="primary-button" @tap="useAiQuestion(question)">填入题目表单</button>
        </view>
      </view>
    </view>

    <template v-if="activeTab === 'questions'">
      <view class="filter-row">
        <SelectField
          v-model="questionTypeFilter"
          :options="[
            { id: '', name: '全部题型' },
            { id: 'SINGLE', name: '单选' },
            { id: 'MULTIPLE', name: '多选' },
            { id: 'TRUE_FALSE', name: '判断' },
            { id: 'SUBJECTIVE', name: '主观题' }
          ]"
          placeholder="全部题型"
          @change="load(true)"
        />
        <SelectField
          v-if="courseId"
          v-model="questionKnowledgePointFilter"
          :options="[{ id: '', name: '全部知识点' }, ...knowledgePoints]"
          placeholder="全部知识点"
          @change="load(true)"
        />
      </view>
      <view
        v-for="question in questions"
        :key="question.id"
        :class="['surface', 'question-row', { selected: selectedQuestions.includes(question.id) }]"
        @tap="canManage && toggleQuestion(question)"
      >
        <view class="row-between">
          <text class="type-tag">{{ questionType(question.type) }}</text>
          <view v-if="canManage" :class="['selection-checkbox', { checked: selectedQuestions.includes(question.id) }]">
            <text v-if="selectedQuestions.includes(question.id)">✓</text>
          </view>
        </view>
        <text class="stem">{{ question.stem }}</text>
        <text class="muted">{{ question.scope }} · {{ question.reviewStatus || '未共享' }}</text>
        <text v-if="question.reviewStatus === 'REJECTED' && question.reviewReason" class="review-reason">审核意见：{{ question.reviewReason }}</text>
        <text class="report-action" @tap.stop="reportContent('QUESTION', question.id)">举报题目</text>
        <view v-if="canManage && canEditQuestion(question)" class="question-actions">
          <text @tap.stop="editQuestion(question)">编辑</text>
          <text @tap.stop="deleteQuestion(question)">删除</text>
        </view>
        <button
          v-if="canSubmitReview && question.reviewStatus !== 'PENDING' && question.reviewStatus !== 'APPROVED'"
          class="secondary-button share-button"
          @tap.stop="submitForReview(question)"
        >{{ question.reviewStatus === 'REJECTED' ? '重新提交审核' : '提交到共享题库' }}</button>
      </view>
      <view v-if="!questions.length" class="surface empty">还没有题目记录。</view>
      <view class="pagination-control">
        <button v-if="questionHasMore" class="secondary-button" :loading="questionLoading" @tap="load(false)">加载更多题目</button>
        <text v-else>已显示 {{ questions.length }} / {{ questionTotal }} 道题目</text>
      </view>
      <button v-if="canManage" class="primary-button action-button" @tap="toggleQuestionForm">＋ 新建题目</button>
      <view v-if="creating" class="surface create-card">
        <text class="form-title">{{ editingQuestionId ? '编辑题目' : '编写一道题目' }}</text>
        <picker :range="['SINGLE', 'MULTIPLE', 'TRUE_FALSE', 'SUBJECTIVE']" @change="form.type = ['SINGLE', 'MULTIPLE', 'TRUE_FALSE', 'SUBJECTIVE'][Number($event.detail.value)]">
          <view class="form-input picker-value">题型：{{ questionType(form.type) }}</view>
        </picker>
        <textarea v-model="form.stem" class="text-area" placeholder="题干内容" maxlength="10000" />
        <textarea v-if="['SINGLE', 'MULTIPLE'].includes(form.type)" v-model="form.optionsText" class="text-area" placeholder="每行一个选项，例如：&#10;地球&#10;月球" />
        <input v-if="['SINGLE', 'MULTIPLE'].includes(form.type)" v-model="form.answerText" class="form-input" placeholder="标准答案编号，如 A 或 A,C" />
        <textarea v-if="form.type === 'SUBJECTIVE'" v-model="form.answerText" class="text-area compact" placeholder="参考答案（可选）" />
        <picker v-if="form.type === 'TRUE_FALSE'" :range="['true', 'false']" @change="form.answerText = ['true', 'false'][Number($event.detail.value)]">
          <view class="form-input picker-value">判断答案：{{ form.answerText }}</view>
        </picker>
        <view v-if="courseId && knowledgePoints.length" class="knowledge-picker">
          <text class="muted">关联知识点</text>
          <view class="knowledge-tags">
            <text
              v-for="point in knowledgePoints"
              :key="point.id"
              :class="['knowledge-tag', { selected: selectedKnowledgePointIds.includes(point.id) }]"
              @tap="selectedKnowledgePointIds = selectedKnowledgePointIds.includes(point.id)
                ? selectedKnowledgePointIds.filter(id => id !== point.id)
                : [...selectedKnowledgePointIds, point.id]"
            >{{ point.name }}</text>
          </view>
        </view>
        <textarea v-model="form.analysis" class="text-area compact" placeholder="解析（可选）" />
        <button class="primary-button" :loading="saving" @tap="createQuestion">{{ editingQuestionId ? '保存修改' : '保存题目' }}</button>
        <button class="secondary-button" @tap="resetQuestionForm">取消</button>
      </view>
      <view v-if="canManage && selectedQuestions.length" class="surface paper-builder">
        <text class="form-title">{{ editingPaperId ? '编辑试卷' : `将已选题目组成试卷（${selectedQuestions.length}）` }}</text>
        <input v-model="paperName" class="form-input" placeholder="试卷名称" maxlength="200" />
        <view v-for="questionId in selectedQuestions" :key="questionId" class="paper-score-row">
          <text>{{ questionName(questionId) }}</text>
          <input v-model="scores[questionId]" class="form-input score-input" type="digit" placeholder="分值" />
        </view>
        <button class="secondary-button" @tap="createPaper">{{ editingPaperId ? '保存试卷修改' : '创建试卷草稿' }}</button>
        <button v-if="editingPaperId" class="secondary-button" @tap="editingPaperId = ''; paperName = ''; selectedQuestions = []; scores = {}">取消编辑</button>
      </view>
    </template>
    <template v-else>
      <view v-for="paper in papers" :key="paper.id" class="surface paper-card">
        <text class="paper-name">{{ paper.name }}</text><text class="muted">{{ paper.questions?.length || 0 }} 道题 · {{ paper.totalScore }} 分</text>
        <view class="paper-actions">
          <text @tap="editPaper(paper)">编辑试卷</text>
          <text @tap="deletePaper(paper)">删除试卷</text>
        </view>
      </view>
      <view v-if="!papers.length" class="surface empty">还没有试卷。先从题库中选择题目创建试卷。</view>
      <view class="pagination-control">
        <button v-if="paperHasMore" class="secondary-button" :loading="paperLoading" @tap="loadMorePapers">加载更多试卷</button>
        <text v-else>已显示 {{ papers.length }} / {{ paperTotal }} 份试卷</text>
      </view>
    </template>
    <text v-if="questionLoading" class="loading">正在载入…</text>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.bank-page { padding-top: 42rpx; }
.tabs { display: flex; gap: 30rpx; margin: 20rpx 0; border-bottom: 1rpx solid #dce2e8; }
.tabs text { padding: 12rpx 2rpx; color: #93979b; font-size: 21rpx; }
.tabs .active { border-bottom: 4rpx solid var(--secondary); color: var(--brand); font-weight: 600; }
.ai-toggle { margin-bottom: 14rpx; }
.ai-card { margin-bottom: 18rpx; padding: 20rpx; }
.ai-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10rpx; }
.ai-task-message { display: block; margin-top: 12rpx; color: var(--muted); font-size: 18rpx; line-height: 1.55; }
.ai-task-failed { color: #a34040; }
.ai-question { margin-top: 14rpx; padding: 18rpx; border: 1rpx solid var(--line); border-radius: 14rpx; background: var(--card); }
.ai-question-title, .ai-question-option, .ai-question-meta, .ai-question-analysis { display: block; white-space: pre-wrap; user-select: text; }
.ai-question-title { color: var(--ink); font-size: 20rpx; font-weight: 650; line-height: 1.55; }
.ai-question-option, .ai-question-meta, .ai-question-analysis { margin-top: 8rpx; color: var(--muted); font-size: 18rpx; line-height: 1.5; }
.ai-question-actions { display: flex; gap: 10rpx; margin-top: 14rpx; }
.ai-question-actions button { min-width: 0; min-height: 64rpx; flex: 1; margin: 0; padding: 0 10rpx; font-size: 17rpx; }
.knowledge-card { margin: 14rpx 0; padding: 18rpx; }
.knowledge-form { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 8rpx; align-items: center; }
.knowledge-form .form-input, .knowledge-form :deep(.select-field) { margin: 0; }
.knowledge-list { margin-top: 14rpx; }
.knowledge-row, .paper-score-row { display: flex; align-items: center; justify-content: space-between; gap: 12rpx; padding: 10rpx 0; border-top: 1rpx solid #e7ebee; color: #464c51; font-size: 18rpx; }
.knowledge-actions, .paper-actions, .question-actions { display: flex; gap: 16rpx; color: var(--brand); font-size: 17rpx; }
.filter-row { display: grid; grid-template-columns: repeat(auto-fit, minmax(220rpx, 1fr)); gap: 12rpx; margin: 10rpx 0; }
.filter-row :deep(.select-field) { margin: 0; }
.question-actions, .paper-actions { margin-top: 12rpx; }
.knowledge-picker { margin: 12rpx 0; }
.knowledge-tags { display: flex; flex-wrap: wrap; gap: 8rpx; margin-top: 8rpx; }
.knowledge-tag { padding: 7rpx 12rpx; border: 1rpx solid #d8dde1; border-radius: 16rpx; color: #696d71; font-size: 17rpx; }
.knowledge-tag.selected { border-color: #495967; background: #eceff2; color: #354553; }
.score-input { width: 100rpx; margin: 0; text-align: right; }
.paper-score-row { justify-content: flex-start; }
.paper-score-row text { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.ai-output { display: block; margin: 15rpx 0; padding: 14rpx; border-radius: 10rpx; background: #eff2f5; color: #464c51; font-size: 18rpx; line-height: 1.6; }
.question-row, .paper-card { margin-bottom: 12rpx; padding: 18rpx; }
.question-row { border: 1rpx solid transparent; transition: border-color .16s ease, background-color .16s ease; }
.question-row.selected { border-color: rgba(67, 81, 94, .38); background: #eff2f5; }
.share-button { margin-top: 12rpx; }
.report-action { display: inline-block; margin-top: 10rpx; color: #878b8f; font-size: 17rpx; }
.type-tag { color: var(--secondary); font-size: 17rpx; }
.stem { display: block; margin: 12rpx 0; color: #353b41; font-size: 22rpx; line-height: 1.5; }
.review-reason { display: block; margin-top: 8rpx; color: #59728a; font-size: 19rpx; line-height: 1.5; }
.muted { color: #909497; font-size: 17rpx; }
.selection-checkbox { display: flex; width: 34rpx; height: 34rpx; align-items: center; justify-content: center; border: 2rpx solid #c6cbd0; border-radius: 8rpx; background: #ffffff; }
.selection-checkbox.checked { border-color: #495967; background: #495967; box-shadow: 0 0 0 5rpx rgba(73, 89, 103, .1); }
.selection-checkbox text { color: #ffffff; font-size: 21rpx; font-weight: 700; line-height: 1; }
.empty { padding: 36rpx; color: #8b8f92; text-align: center; }
.action-button { margin: 18rpx 0; }
.create-card, .paper-builder { margin: 14rpx 0; padding: 20rpx; }
.form-title { display: block; margin-bottom: 13rpx; color: var(--brand); font-size: 23rpx; font-weight: 600; }
.picker-value { display: flex; align-items: center; color: #73787c; }
.text-area { width: auto; min-height: 150rpx; margin: 12rpx 0; padding: 15rpx; border: 1rpx solid #dde2e6; border-radius: 12rpx; background: #f8fafb; font-size: 20rpx; }
.text-area.compact { min-height: 95rpx; }
.create-card .primary-button, .paper-builder .secondary-button { margin-top: 10rpx; }
.paper-name { display: block; margin-bottom: 8rpx; color: #3b4045; font: 500 25rpx Georgia, serif; }
.loading { display: block; padding: 22rpx; color: #909497; text-align: center; }
</style>
