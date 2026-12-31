<script setup>
import { onLoad, onShow, onUnload } from '@dcloudio/uni-app'
import { computed, reactive, ref } from 'vue'
import { AI_REQUEST_TIMEOUT, api } from '../services/api'
import { hasPermission, notifyError, requireSession, userRoles } from '../services/format'

const courseId = ref('')
const courseName = ref('')
const aiLoading = ref(false)
const taskConnectionLost = ref(false)
const task = ref(null)
const taskResult = ref(null)
const savedQuestions = ref([])
const settingsOpen = ref(false)
const form = reactive({ topic: '', type: 'SINGLE', count: 3, difficulty: '中等' })
let taskPollTimer = null

const canGenerate = computed(() => {
  const roles = userRoles()
  return roles.includes('teacher')
    && !roles.includes('admin')
    && hasPermission('menu.ai')
    && hasPermission('ai.teach')
})
const generatedQuestions = computed(() => {
  if (!taskResult.value?.answer) return []
  try {
    const parsed = parseQuestions(taskResult.value.answer)
    return Array.isArray(parsed) ? parsed : [parsed]
  } catch {
    return []
  }
})
const taskMessage = computed(() => {
  if (!task.value) return ''
  if (task.value.status === 'PENDING') return '任务已提交，正在等待 AI 开始出题。'
  if (task.value.status === 'RUNNING') {
    const offline = taskConnectionLost.value ? '暂时无法获取进度，正在重试。' : 'AI 正在整理课程内容。'
    return `${offline} 已生成 ${task.value.generatedCount || 0} / ${task.value.requestedCount || form.count} 道。`
  }
  if (task.value.status === 'FAILED') {
    return `本次生成未能完成：${task.value.errorMessage || '请稍后重试。'}`
  }
  return `已生成 ${task.value.generatedCount || generatedQuestions.value.length} 道题目。`
})

onLoad(options => {
  courseId.value = options.courseId || ''
  if (!courseId.value) {
    uni.showToast({ title: '请从具体课程题库进入 AI 出题', icon: 'none' })
    setTimeout(navigateBack, 500)
  } else if (!canGenerate.value) {
    uni.showToast({ title: '当前账号没有 AI 出题权限', icon: 'none' })
    setTimeout(navigateBack, 500)
  }
})
onShow(() => {
  loadCourse()
  resumeTask()
})
onUnload(stopTaskPolling)

async function loadCourse() {
  if (!courseId.value || !requireSession()) return
  try {
    const course = await api.get(`/courses/${encodeURIComponent(courseId.value)}`)
    courseName.value = course.name || ''
  } catch (error) { notifyError(error) }
}

async function generateQuestions() {
  if (!requireSession() || aiLoading.value || !form.topic.trim()) return
  stopTaskPolling()
  task.value = null
  taskResult.value = null
  taskConnectionLost.value = false
  savedQuestions.value = []
  aiLoading.value = true
  try {
    const result = await api.post(
      `/ai/courses/${encodeURIComponent(courseId.value)}/questions/generate`,
      {
        topic: form.topic.trim(),
        type: form.type,
        count: Number(form.count),
        difficulty: form.difficulty,
        includeMaterials: true
      },
      AI_REQUEST_TIMEOUT
    )
    if (!result?.id) throw new Error('服务未返回出题任务编号，请重试')
    beginTask(result.id)
  } catch (error) {
    aiLoading.value = false
    notifyError(error)
  }
}

function beginTask(taskId, requestedCount = Number(form.count) || 3) {
  task.value = {
    id: taskId,
    status: 'PENDING',
    requestedCount,
    generatedCount: 0
  }
  aiLoading.value = true
  uni.setStorageSync('aiQuestionGenerationTask', {
    id: taskId,
    courseId: courseId.value,
    requestedCount
  })
  pollTask(taskId)
}

function resumeTask() {
  if (!courseId.value) return
  const saved = uni.getStorageSync('aiQuestionGenerationTask')
  if (!saved?.id || saved.courseId !== courseId.value || task.value?.id === saved.id) return
  beginTask(saved.id, saved.requestedCount)
}

function stopTaskPolling() {
  if (taskPollTimer) clearTimeout(taskPollTimer)
  taskPollTimer = null
}

function scheduleTaskPoll(taskId) {
  stopTaskPolling()
  taskPollTimer = setTimeout(() => pollTask(taskId), 2500)
}

async function pollTask(taskId) {
  if (task.value?.id !== taskId) return
  try {
    const current = await api.get(`/ai/question-generation-tasks/${encodeURIComponent(taskId)}`)
    if (task.value?.id !== taskId) return
    task.value = current
    taskConnectionLost.value = false
    if (current.answer) {
      taskResult.value = {
        answer: current.answer,
        materialSources: current.materialSources || []
      }
    }
    if (current.status === 'COMPLETED' || current.status === 'FAILED') {
      aiLoading.value = false
      uni.removeStorageSync('aiQuestionGenerationTask')
      if (current.status === 'COMPLETED') {
        uni.showToast({ title: `已生成 ${current.generatedCount} 道题目`, icon: 'success' })
      }
      return
    }
    aiLoading.value = true
    scheduleTaskPoll(taskId)
  } catch {
    if (task.value?.id !== taskId) return
    taskConnectionLost.value = true
    aiLoading.value = true
    scheduleTaskPoll(taskId)
  }
}

function parseQuestions(answer) {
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
    if (start < 0 || end <= start) throw new Error('AI 返回内容无法识别')
    return JSON.parse(text.slice(start, end + 1))
  }
}

function questionOptions(question) {
  const source = question.options ?? question.choices ?? question.optionList
  const items = Array.isArray(source)
    ? source
    : typeof source === 'string'
      ? source.split(/\r?\n/)
      : source && typeof source === 'object'
        ? Object.values(source)
        : []
  return items.map(option => {
    const content = typeof option === 'string'
      ? option.replace(/^\s*[A-H][\s.)、:：-]+/i, '').trim()
      : String(option?.content ?? option?.text ?? option?.label ?? option?.value ?? '').trim()
    return content
  }).filter(Boolean)
}

function questionAnswer(question) {
  return Array.isArray(question.answer)
    ? question.answer.join('、')
    : String(question.answer || '')
}

function questionType(type) {
  return ({
    SINGLE: '单选题',
    MULTIPLE: '多选题',
    TRUE_FALSE: '判断题',
    SUBJECTIVE: '主观题'
  })[type] || type
}

function copyQuestion(question) {
  const text = [
    question.stem,
    ...questionOptions(question).map((option, index) => `${String.fromCharCode(65 + index)}. ${option}`),
    `答案：${questionAnswer(question)}`,
    question.analysis ? `解析：${question.analysis}` : ''
  ].filter(Boolean).join('\n')
  uni.setClipboardData({
    data: text,
    success: () => uni.showToast({ title: '题目已复制', icon: 'success' }),
    fail: () => uni.showToast({ title: '复制失败，请检查剪贴板权限', icon: 'none' })
  })
}

async function addQuestionToBank(question, index) {
  if (savedQuestions.value.includes(index)) return
  const type = question.type || form.type
  const options = questionOptions(question)
  if (!question.stem?.trim()) {
    return uni.showToast({ title: '题目缺少题干，无法加入题库', icon: 'none' })
  }
  if (['SINGLE', 'MULTIPLE'].includes(type) && options.length < 2) {
    return uni.showToast({ title: '题目选项不完整，无法加入题库', icon: 'none' })
  }
  const answer = Array.isArray(question.answer)
    ? question.answer
    : String(question.answer || '').split(/[,，、]/).map(value => value.trim()).filter(Boolean)
  const payload = {
    courseId: courseId.value,
    type,
    stem: question.stem.trim(),
    options: ['SINGLE', 'MULTIPLE'].includes(type)
      ? options.map((content, optionIndex) => ({
        id: String.fromCharCode(65 + optionIndex),
        content
      }))
      : [],
    answer: type === 'TRUE_FALSE'
      ? answer.map(value => String(value).toLowerCase())
      : answer,
    analysis: question.analysis || null,
    knowledgePointIds: []
  }
  try {
    await api.post('/questions', payload)
    savedQuestions.value = [...savedQuestions.value, index]
    uni.showToast({ title: '已加入课程题库', icon: 'success' })
  } catch (error) { notifyError(error) }
}
</script>

<template>
  <WebPageShell>
    <view class="app-shell generator-page">
      <view class="generator-hero">
        <text class="course-context">{{ courseName || '课程题库' }}</text>
        <text class="display-title">把一节课，拆成好问题。</text>
        <text class="hero-copy">写下主题，AI 会结合课程资料生成题目。你可以逐题检查，再放进题库。</text>
      </view>

      <view class="prompt-area">
        <text class="prompt-label">这次想考什么？</text>
        <textarea
          v-model="form.topic"
          data-testid="ai-question-topic"
          class="topic-input"
          maxlength="500"
          placeholder="例如：二分查找的边界条件与复杂度分析"
        />
        <text class="prompt-count">{{ form.topic.length }} / 500</text>
      </view>

      <view class="settings">
        <text class="settings-toggle" @tap="settingsOpen = !settingsOpen">
          {{ settingsOpen ? '收起设置' : `设置 · ${questionType(form.type)} · ${form.count} 道 · ${form.difficulty}` }}
        </text>
        <view v-if="settingsOpen" class="settings-fields">
          <picker
            :range="['单选题', '多选题', '判断题', '主观题']"
            :value="['SINGLE', 'MULTIPLE', 'TRUE_FALSE', 'SUBJECTIVE'].indexOf(form.type)"
            @change="form.type = ['SINGLE', 'MULTIPLE', 'TRUE_FALSE', 'SUBJECTIVE'][Number($event.detail.value)]"
          >
            <view class="setting-value">题型　{{ questionType(form.type) }}　⌄</view>
          </picker>
          <picker
            :range="['1 道', '2 道', '3 道', '4 道', '5 道', '6 道', '7 道', '8 道', '9 道', '10 道']"
            :value="Number(form.count) - 1"
            @change="form.count = Number($event.detail.value) + 1"
          >
            <view class="setting-value">数量　{{ form.count }} 道　⌄</view>
          </picker>
          <picker
            :range="['简单', '中等', '困难']"
            :value="['简单', '中等', '困难'].indexOf(form.difficulty)"
            @change="form.difficulty = ['简单', '中等', '困难'][Number($event.detail.value)]"
          >
            <view class="setting-value">难度　{{ form.difficulty }}　⌄</view>
          </picker>
        </view>
      </view>

      <button
        data-testid="ai-question-generate"
        class="primary-button generate-button"
        :loading="aiLoading"
        :disabled="aiLoading || !form.topic.trim()"
        @tap="generateQuestions"
      >
        {{ aiLoading ? '正在整理课程内容' : '开始出题' }}
      </button>
      <text v-if="taskMessage" data-testid="ai-question-task-status" class="task-status" :class="{ failed: task?.status === 'FAILED' }">
        {{ taskMessage }}
      </text>

      <view v-if="taskResult && !aiLoading && !generatedQuestions.length" class="generation-error">
        AI 已返回内容，但题目格式无法识别。调整主题或减少数量后可以重新生成。
      </view>
      <view v-if="generatedQuestions.length" class="generated-list">
        <view class="results-heading">
          <text>生成结果</text>
          <text>{{ generatedQuestions.length }} 道</text>
        </view>
        <view
          v-for="(question, index) in generatedQuestions"
          :key="`${index}-${question.stem}`"
          data-testid="ai-generated-question"
          class="generated-question"
        >
          <view class="question-heading">
            <text class="question-number">{{ String(index + 1).padStart(2, '0') }}</text>
            <text class="question-type">{{ questionType(question.type || form.type) }}</text>
          </view>
          <text class="question-stem">{{ question.stem }}</text>
          <text
            v-for="(option, optionIndex) in questionOptions(question)"
            :key="optionIndex"
            class="question-option"
          >{{ String.fromCharCode(65 + optionIndex) }}　{{ option }}</text>
          <view class="answer-block">
            <text class="answer-label">参考答案</text>
            <text class="answer-text">{{ questionAnswer(question) }}</text>
            <text v-if="question.analysis" class="answer-analysis">{{ question.analysis }}</text>
          </view>
          <view class="question-actions">
            <text class="copy-action" @tap="copyQuestion(question)">复制</text>
            <button
              class="add-question-button"
              :disabled="savedQuestions.includes(index)"
              @tap="addQuestionToBank(question, index)"
            >
              {{ savedQuestions.includes(index) ? '已加入题库' : '加入课程题库' }}
            </button>
          </view>
        </view>
      </view>
      <text v-if="taskResult?.materialSources?.length" class="material-sources">
        参考课程资料：{{ taskResult.materialSources.join('、') }}
      </text>
    </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.generator-page {
  max-width: 900rpx;
  padding-top: 32rpx;
  padding-bottom: 70rpx;
  color: #354553;
}
.generator-hero {
  margin: 34rpx 0 40rpx;
}
.course-context {
  display: block;
  margin-bottom: 13rpx;
  color: #718496;
  font-size: 18rpx;
}
.display-title {
  display: block;
  color: #354553;
  font-size: 38rpx;
  font-weight: 650;
  line-height: 1.35;
}
.hero-copy {
  display: block;
  max-width: 700rpx;
  margin-top: 15rpx;
  color: #718496;
  font-size: 19rpx;
  line-height: 1.65;
}
.prompt-area {
  position: relative;
  padding: 0 0 12rpx;
  border-bottom: 2rpx solid #aebdc9;
}
.prompt-label {
  display: block;
  margin-bottom: 10rpx;
  color: #53697b;
  font-size: 18rpx;
  font-weight: 600;
}
.topic-input {
  box-sizing: border-box;
  width: 100%;
  min-height: 150rpx;
  padding: 8rpx 0 24rpx;
  color: #354553;
  font-size: 23rpx;
  line-height: 1.6;
}
.prompt-count {
  position: absolute;
  right: 0;
  bottom: 8rpx;
  color: #96a2ac;
  font-size: 15rpx;
}
.settings {
  margin-top: 17rpx;
}
.settings-toggle {
  display: inline-block;
  padding: 10rpx 0;
  color: #6a86a0;
  font-size: 18rpx;
}
.settings-fields {
  display: flex;
  flex-wrap: wrap;
  gap: 8rpx 24rpx;
  padding: 8rpx 0 16rpx;
}
.setting-value {
  padding: 9rpx 0;
  color: #53697b;
  font-size: 17rpx;
}
.generate-button {
  width: 100%;
  max-width: 330rpx;
  margin: 13rpx 0 0;
  background: #536e85;
}
.task-status {
  display: block;
  margin-top: 16rpx;
  color: #718496;
  font-size: 18rpx;
  line-height: 1.6;
}
.task-status.failed, .generation-error {
  color: #9a5550;
}
.generation-error {
  margin-top: 22rpx;
  padding-left: 14rpx;
  border-left: 3rpx solid #bd7c6d;
  font-size: 18rpx;
  line-height: 1.6;
}
.generated-list {
  margin-top: 44rpx;
}
.results-heading {
  display: flex;
  justify-content: space-between;
  padding-bottom: 14rpx;
  border-bottom: 1rpx solid #d5dee5;
  color: #53697b;
  font-size: 19rpx;
  font-weight: 600;
}
.results-heading text:last-child {
  color: #8b9aa6;
  font-weight: 400;
}
.generated-question {
  padding: 24rpx 0 22rpx;
  border-bottom: 1rpx solid #d5dee5;
}
.question-heading {
  display: flex;
  align-items: baseline;
  gap: 12rpx;
  margin-bottom: 11rpx;
}
.question-number {
  color: #6a86a0;
  font-size: 22rpx;
  font-weight: 700;
}
.question-type {
  color: #8b9aa6;
  font-size: 16rpx;
}
.question-stem, .question-option, .answer-label, .answer-text, .answer-analysis {
  display: block;
  white-space: pre-wrap;
}
.question-stem {
  color: #354553;
  font-size: 21rpx;
  font-weight: 600;
  line-height: 1.65;
}
.question-option {
  margin-top: 9rpx;
  color: #53697b;
  font-size: 18rpx;
  line-height: 1.55;
}
.answer-block {
  margin-top: 17rpx;
  padding-left: 14rpx;
  border-left: 2rpx solid #c1cdd6;
}
.answer-label {
  color: #8b9aa6;
  font-size: 15rpx;
}
.answer-text, .answer-analysis {
  margin-top: 5rpx;
  color: #53697b;
  font-size: 17rpx;
  line-height: 1.6;
}
.answer-analysis {
  color: #718496;
}
.question-actions {
  display: flex;
  align-items: center;
  gap: 22rpx;
  margin-top: 16rpx;
}
.copy-action {
  color: #6a86a0;
  font-size: 17rpx;
}
.add-question-button {
  min-height: 58rpx;
  margin: 0;
  padding: 0 20rpx;
  border: 1rpx solid #aebdc9;
  border-radius: 4rpx;
  background: transparent;
  color: #536e85;
  font-size: 17rpx;
  line-height: 58rpx;
}
.material-sources {
  display: block;
  margin-top: 18rpx;
  color: #8b9aa6;
  font-size: 16rpx;
  line-height: 1.6;
}
@media screen and (max-width: 560px) {
  .generator-hero { margin-top: 25rpx; }
  .display-title { font-size: 33rpx; }
  .settings-fields { display: grid; grid-template-columns: 1fr 1fr; }
  .generate-button { max-width: none; }
}
</style>
