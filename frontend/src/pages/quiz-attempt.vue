<script setup>
import { onLoad, onUnload } from '@dcloudio/uni-app'
import { computed, ref } from 'vue'
import { AI_REQUEST_TIMEOUT, api } from '../services/api'
import { chooseAiImage as chooseImageForAi } from '../services/ai-image'
import { notifyError, requireSession } from '../services/format'

const attemptId = ref('')
const quizId = ref('')
const attempt = ref(null)
const questions = ref([])
const answers = ref({})
const results = ref(null)
const gradingData = ref(null)
const gradeMode = ref(false)
const correctionRequestId = ref('')
const correctionRequest = ref(null)
const correctionHistory = ref([])
const gradeScores = ref({})
const gradeComments = ref({})
const saving = ref(false)
const submitting = ref(false)
const submitted = ref(false)
const remainingSeconds = ref(null)
const aiEnabled = ref(false)
const timed = ref(true)
const aiPrompts = ref({})
const aiAnswers = ref({})
const aiImages = ref({})
const aiLoadingQuestion = ref('')
let clock = null
let saveTimer = null
let savePromise = null

const answeredCount = computed(() => questions.value.filter(question => {
  const value = answers.value[question.questionId]
  return Array.isArray(value) && value.some(item => String(item || '').trim() !== '')
}).length)

const timeLabel = computed(() => {
  if (remainingSeconds.value === null) return ''
  const minutes = Math.floor(Math.max(0, remainingSeconds.value) / 60)
  const seconds = Math.max(0, remainingSeconds.value) % 60
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
})

onLoad(async options => {
  quizId.value = options.quizId || ''
  attemptId.value = options.attemptId || ''
  if (!requireSession()) return
  if (options.grade) {
    gradeMode.value = true
    correctionRequestId.value = options.correctionRequestId || ''
    return loadGrading()
  }
  if (options.results) return loadResults()
  if (!attemptId.value) return
  await loadAttempt()
})
onUnload(() => {
  if (clock) clearInterval(clock)
  if (saveTimer) clearTimeout(saveTimer)
})

async function loadAttempt() {
  try {
    const detail = await api.get(`/quiz-attempts/${encodeURIComponent(attemptId.value)}`)
    attempt.value = detail.attempt
    submitted.value = attempt.value.status !== 'IN_PROGRESS'
    if (submitted.value) {
      results.value = await api.get(`/quizzes/${encodeURIComponent(quizId.value)}/results/mine`)
      return
    }
    const started = await api.post(`/quizzes/${encodeURIComponent(quizId.value)}/attempts`)
    questions.value = started.questions || []
    aiEnabled.value = Boolean(started.aiEnabled)
    timed.value = started.timed !== false
    for (const item of detail.answers || []) answers.value[item.questionId] = item.answer || []
    if (timed.value) {
      const deadline = new Date(attempt.value.deadlineAt).getTime()
      remainingSeconds.value = Math.max(0, Math.floor((deadline - Date.now()) / 1000))
      clock = setInterval(() => {
        remainingSeconds.value = Math.max(0, remainingSeconds.value - 1)
        if (remainingSeconds.value === 0 && !submitted.value) submit(true)
      }, 1000)
    }
  } catch (error) { notifyError(error) }
}

async function askQuestionAi(question) {
  if (!aiEnabled.value || aiLoadingQuestion.value) return
  aiLoadingQuestion.value = question.questionId
  try {
    const image = aiImages.value[question.questionId]
    aiAnswers.value[question.questionId] = await api.post(`/ai/quizzes/${encodeURIComponent(quizId.value)}/answer`, {
      attemptId: attemptId.value,
      questionId: question.questionId,
      question: aiPrompts.value[question.questionId] || '请讲解这道题的考点和思路',
      imageBase64: image?.base64 || null,
      imageMimeType: image?.mimeType || null
    }, AI_REQUEST_TIMEOUT)
  } catch (error) { notifyError(error) }
  finally { aiLoadingQuestion.value = '' }
}

async function chooseAiImage(question) {
  try {
    const image = await chooseImageForAi()
    aiImages.value[question.questionId] = image
  } catch (error) {
    if (error?.errMsg?.includes('cancel')) return
    notifyError(error)
  }
}

function removeAiImage(question) {
  delete aiImages.value[question.questionId]
  delete aiAnswers.value[question.questionId]
}

function selectAnswer(question, optionId, checked) {
  if (submitted.value || submitting.value) return
  const current = [...(answers.value[question.questionId] || [])]
  const multiple = ['MULTIPLE_CHOICE', 'MULTIPLE'].includes(question.type)
  const next = multiple
    ? checked ? [...new Set([...current, optionId])] : current.filter(value => value !== optionId)
    : [optionId]
  answers.value[question.questionId] = next
  scheduleSave()
}

function scheduleSave() {
  if (submitted.value || submitting.value || !attemptId.value) return
  if (saveTimer) clearTimeout(saveTimer)
  saveTimer = setTimeout(saveAnswers, 650)
}

function saveAnswers() {
  if (submitted.value || submitting.value) return Promise.resolve()
  if (savePromise) return savePromise
  saving.value = true
  savePromise = api.put(`/quiz-attempts/${encodeURIComponent(attemptId.value)}/answers`, { answers: toAnswerList() })
    .catch(error => {
      if (!submitting.value) notifyError(error)
    })
    .finally(() => {
      saving.value = false
      savePromise = null
    })
  return savePromise
}

function toAnswerList() {
  return questions.value.map(question => ({
    questionId: question.questionId,
    answer: answers.value[question.questionId] || []
  }))
}

async function submit(timeout = false) {
  if (submitted.value || submitting.value) return
  const confirmed = timeout || await new Promise(resolve => uni.showModal({
    title: '提交测验',
    content: '确认提交当前答案？提交后不能继续修改。',
    success: result => resolve(result.confirm),
    fail: () => resolve(false)
  }))
  if (!confirmed || submitted.value || submitting.value) return
  submitting.value = true
  if (saveTimer) {
    clearTimeout(saveTimer)
    saveTimer = null
  }
  try {
    if (savePromise) await savePromise
    await api.post(`/quiz-attempts/${encodeURIComponent(attemptId.value)}/submit`, { answers: toAnswerList() })
    submitted.value = true
    if (clock) clearInterval(clock)
    uni.showToast({ title: timeout ? '时间到，测验已提交' : '测验已提交', icon: 'success' })
  } catch (error) { notifyError(error) }
  finally { submitting.value = false }
}

async function loadResults() {
  try {
    results.value = await api.get(`/quizzes/${encodeURIComponent(quizId.value)}/results/mine`)
  } catch (error) { notifyError(error) }
}

async function loadGrading() {
  try {
    gradingData.value = await api.get(`/teacher/quiz-attempts/${encodeURIComponent(attemptId.value)}`)
    if (correctionRequestId.value) {
      correctionRequest.value = await api.get(`/teacher/grade-corrections/${encodeURIComponent(correctionRequestId.value)}`)
      correctionHistory.value = await api.get(`/grade-corrections/${encodeURIComponent(correctionRequestId.value)}/items`)
      for (const item of correctionHistory.value) {
        gradeScores.value[item.questionId] = String(item.newScore)
        gradeComments.value[item.questionId] = item.newComment || ''
      }
    }
    for (const question of gradingData.value.questions || []) {
      if (['SUBJECTIVE', 'ESSAY'].includes(question.type)) {
        if (gradeScores.value[question.questionId] === undefined) {
          gradeScores.value[question.questionId] = question.score === null ? '' : String(question.score)
          gradeComments.value[question.questionId] = question.comment || ''
        }
      }
    }
  } catch (error) { notifyError(error) }
}

async function saveGrades() {
  const subjective = (gradingData.value?.questions || []).filter(question => ['SUBJECTIVE', 'ESSAY'].includes(question.type))
  if (!subjective.length) return uni.showToast({ title: '本次作答没有需要人工批改的题目', icon: 'none' })
  const grades = subjective.map(question => ({
    questionId: question.questionId,
    score: Number(gradeScores.value[question.questionId]),
    comment: gradeComments.value[question.questionId] || ''
  }))
  if (subjective.some(question => gradeScores.value[question.questionId] === '')
    || grades.some(grade => !Number.isFinite(grade.score) || grade.score < 0)) {
    return uni.showToast({ title: '请为每道主观题填写有效得分', icon: 'none' })
  }
  try {
    if (correctionRequestId.value) {
      await api.put(`/teacher/grade-corrections/${encodeURIComponent(correctionRequestId.value)}`, { grades })
    } else {
      await api.put(`/teacher/quiz-attempts/${encodeURIComponent(attemptId.value)}/grades`, { grades })
    }
    uni.showToast({ title: correctionRequestId.value ? '成绩更正已保存' : '批改结果已保存', icon: 'success' })
    uni.navigateBack()
  } catch (error) { notifyError(error) }
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell attempt-page">
    <view v-if="gradeMode && gradingData">
      <view class="eyebrow">TEACHER REVIEW</view>
      <text class="display-title">{{ correctionRequestId ? '核验成绩更正。' : '给思考，一个回应。' }}</text>
      <view v-if="correctionRequest" class="surface student-summary">
        <text class="answer-label">管理员更正依据</text>
        <text class="answer-copy">{{ correctionRequest.reason }}</text>
      </view>
      <view class="surface student-summary"><text class="student-name">{{ gradingData.student?.name || '学生' }}</text><text class="muted">第 {{ gradingData.attempt?.attemptNo }} 次作答</text></view>
      <view v-for="(question, index) in gradingData.questions || []" :key="question.questionId" class="surface question-card">
        <text class="question-index">QUESTION 0{{ index + 1 }} · {{ question.maxScore }} 分</text>
        <text class="question-text">{{ question.stem }}</text>
        <text class="answer-label">学生回答</text><text class="answer-copy">{{ (question.answer || []).join('、') || '未作答' }}</text>
        <template v-if="['SUBJECTIVE', 'ESSAY'].includes(question.type)">
          <text class="answer-label">参考答案</text><text class="answer-copy">{{ (question.standardAnswer || []).join('、') || '无参考答案' }}</text>
          <text v-if="correctionRequestId" class="muted">当前分数 {{ question.score ?? '—' }} / {{ question.maxScore }}</text>
          <input v-model="gradeScores[question.questionId]" data-testid="grade-score" class="form-input" type="digit" :placeholder="`得分（最高 ${question.maxScore}）`" />
          <textarea v-model="gradeComments[question.questionId]" data-testid="grade-comment" class="essay-input" placeholder="批改意见（可选）" maxlength="4000" />
        </template>
        <text v-else class="auto-grade">客观题已由系统自动判分：{{ question.score ?? '—' }} / {{ question.maxScore }}</text>
      </view>
      <button data-testid="grade-save" class="primary-button submit-button" @tap="saveGrades">{{ correctionRequestId ? '提交成绩更正' : '保存主观题批改' }}</button>
    </view>
    <view v-else-if="results">
      <view class="eyebrow">YOUR RESULT</view>
      <text class="display-title">练习完成。</text>
      <view v-if="!results.length" class="surface empty">你还没有提交本测验的作答记录，因此暂无可查看的成绩。</view>
      <view v-for="result in results" :key="result.attempt.id" class="result-attempt">
        <view class="surface result-card">
          <text class="result-attempt-label">第 {{ result.attempt.attemptNo }} 次作答</text>
          <text class="score">{{ result.attempt.totalScore ?? '—' }}</text>
          <text class="muted">本次得分</text>
        </view>
        <view v-for="(item, index) in result.questions || []" :key="item.questionId" class="surface question-card">
          <text class="question-index">QUESTION 0{{ index + 1 }}</text>
          <text class="question-text">{{ item.stem || `题目 ${index + 1}` }}</text>
          <text class="question-feedback">得分 {{ item.score ?? '待批改' }} / {{ item.maxScore ?? '—' }}</text>
          <text v-if="item.analysis" class="analysis">{{ item.analysis }}</text>
        </view>
      </view>
    </view>
    <view v-else-if="attempt">
      <view class="row-between attempt-head">
        <view><view class="eyebrow">FOCUS TIME</view><text class="display-title">专注作答。</text></view>
        <text v-if="!submitted && timed" class="timer">{{ timeLabel }}</text>
        <text v-else-if="!submitted" class="muted">不限时作答</text>
      </view>
      <text v-if="!submitted" class="completion-count">已完成 {{ answeredCount }} / {{ questions.length }} 题</text>
      <view v-for="(question, index) in questions" :key="question.questionId" data-testid="quiz-question" class="surface question-card">
        <text class="question-index">QUESTION 0{{ index + 1 }} · {{ question.score }} 分</text>
        <text class="question-text">{{ question.stem }}</text>
        <view v-if="question.type === 'TRUE_FALSE'" class="option-row" @tap="!submitted && !submitting && selectAnswer(question, 'true', !(answers[question.questionId] || []).includes('true'))">
          <text :class="['option-check', { selected: (answers[question.questionId] || []).includes('true') }]">{{ (answers[question.questionId] || []).includes('true') ? '✓' : '' }}</text>
          <text class="option-copy">正确</text>
        </view>
        <view v-if="question.type === 'TRUE_FALSE'" class="option-row" @tap="!submitted && !submitting && selectAnswer(question, 'false', !(answers[question.questionId] || []).includes('false'))">
          <text :class="['option-check', { selected: (answers[question.questionId] || []).includes('false') }]">{{ (answers[question.questionId] || []).includes('false') ? '✓' : '' }}</text>
          <text class="option-copy">错误</text>
        </view>
        <view v-for="option in question.options || []" :key="option.id" data-testid="quiz-answer-option" class="option-row" @tap="!submitted && !submitting && selectAnswer(question, option.id, !(answers[question.questionId] || []).includes(option.id))">
          <text :class="['option-check', { selected: (answers[question.questionId] || []).includes(option.id) }]">{{ (answers[question.questionId] || []).includes(option.id) ? '✓' : '' }}</text>
          <text class="option-copy">{{ option.content }}</text>
        </view>
        <textarea v-if="['SUBJECTIVE', 'ESSAY'].includes(question.type)" :value="(answers[question.questionId] || [])[0] || ''" data-testid="quiz-essay-answer" class="essay-input" placeholder="写下你的思路" :disabled="submitted || submitting" @input="answers[question.questionId] = [$event.detail.value]; scheduleSave()" />
        <view v-if="aiEnabled && !submitted" class="ai-helper">
          <text class="answer-label">AI 学习辅助（教师已允许）</text>
          <textarea v-model="aiPrompts[question.questionId]" class="ai-input" placeholder="例如：请提示解题思路，不要直接给答案" maxlength="2000" />
          <view v-if="aiImages[question.questionId]" class="ai-image-preview">
            <image :src="aiImages[question.questionId].previewUrl" mode="aspectFit" />
            <text>{{ aiImages[question.questionId].mimeType }}</text>
            <text class="remove-image" @tap="removeAiImage(question)">移除图片</text>
          </view>
          <view class="ai-actions">
            <button class="secondary-button" :disabled="aiLoadingQuestion === question.questionId" @tap="chooseAiImage(question)">{{ aiImages[question.questionId] ? '更换图片' : '拍照 / 选图' }}</button>
            <button class="secondary-button" :loading="aiLoadingQuestion === question.questionId" :disabled="aiLoadingQuestion === question.questionId" @tap="askQuestionAi(question)">询问 AI</button>
          </view>
          <text v-if="aiAnswers[question.questionId]?.answer" class="ai-answer">{{ aiAnswers[question.questionId].answer }}</text>
          <text v-if="aiAnswers[question.questionId]?.materialSources?.length" class="ai-sources">参考资料：{{ aiAnswers[question.questionId].materialSources.join('、') }}</text>
        </view>
      </view>
      <view v-if="!questions.length" class="surface empty">当前测验没有可显示的题目。</view>
      <button v-if="!submitted" data-testid="quiz-submit" class="primary-button submit-button" :loading="saving || submitting" :disabled="submitting" @tap="submit(false)">提交测验</button>
      <text v-else class="submitted-note">已提交，等待成绩公布。</text>
    </view>
    <view v-else class="loading">正在载入测验…</view>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.attempt-page { padding-top: 42rpx; padding-bottom: 42rpx; }
.attempt-head { align-items: center; margin-bottom: 18rpx; }
.attempt-head .display-title { margin: 8rpx 0 0; font-size: 34rpx; }
.timer { padding: 10rpx 17rpx; border-radius: 30rpx; background: #dce3e9; color: #587189; font: 600 26rpx Georgia, serif; }
.completion-count { display: block; margin-bottom: 12rpx; color: #717579; font-size: 18rpx; }
.question-card { margin: 14rpx 0; padding: 22rpx; }
.question-index { display: block; color: var(--secondary); font-size: 17rpx; letter-spacing: 1.5rpx; }
.question-text { display: block; margin: 15rpx 0 19rpx; color: #363b40; font: 500 25rpx/1.6 Georgia, serif; }
.option-row { display: flex; align-items: flex-start; margin: 11rpx 0; padding: 13rpx; border-radius: 13rpx; background: #f3f5f7; }
.option-check { display: flex; width: 36rpx; height: 36rpx; flex: 0 0 36rpx; align-items: center; justify-content: center; margin-right: 12rpx; border: 1rpx solid #d0d5d9; border-radius: 50%; color: white; font-size: 20rpx; }
.option-check.selected { border-color: #576470; background: #576470; }
.option-copy { color: #5a5d60; font-size: 21rpx; line-height: 1.55; }
.essay-input { width: auto; min-height: 160rpx; margin-top: 10rpx; padding: 15rpx; border: 1rpx solid #dde2e6; border-radius: 12rpx; font-size: 21rpx; }
.submit-button { margin-top: 18rpx; }
.submitted-note, .loading { display: block; padding: 25rpx; color: #7a7e82; text-align: center; }
.result-card { display: flex; flex-direction: column; align-items: center; margin: 20rpx 0; padding: 35rpx; }
.student-summary { display: flex; align-items: center; justify-content: space-between; margin: 18rpx 0; padding: 17rpx; }
.student-name { color: #3d4247; font-size: 22rpx; font-weight: 600; }
.answer-label { display: block; margin-top: 10rpx; color: #5d7992; font-size: 16rpx; }
.ai-image-preview { display: flex; align-items: center; gap: 12rpx; margin: 12rpx 0; color: #718496; font-size: 16rpx; }
.ai-image-preview image { width: 140rpx; height: 110rpx; background: #e5eaef; }
.remove-image { margin-left: auto; padding: 10rpx 0; color: #8f5350; }
.answer-copy { display: block; margin-top: 5rpx; color: #5a5d60; font-size: 19rpx; line-height: 1.5; }
.auto-grade { display: block; margin-top: 10rpx; color: #6f7880; font-size: 18rpx; }
.score { color: var(--brand); font: 50rpx Georgia, serif; }
.result-attempt-label { display: block; margin-bottom: 10rpx; color: #767b7f; font-size: 18rpx; }
.muted { margin-top: 8rpx; color: #909497; font-size: 18rpx; }
.question-feedback, .analysis { display: block; color: #7d8286; font-size: 19rpx; }
.analysis { margin-top: 12rpx; }
.ai-helper { margin-top: 18rpx; padding-top: 16rpx; border-top: 1rpx solid #dee2e6; }
.ai-input { width: auto; min-height: 100rpx; margin: 10rpx 0; padding: 13rpx; border: 1rpx solid #dce0e4; border-radius: 10rpx; background: #f8f9fa; font-size: 19rpx; }
.ai-actions { display: flex; gap: 10rpx; }
.ai-actions button { flex: 1; font-size: 18rpx; }
.ai-answer { display: block; margin-top: 14rpx; color: #454b51; font-size: 19rpx; line-height: 1.7; white-space: pre-wrap; }
.ai-sources { display: block; margin-top: 8rpx; color: #8a8e92; font-size: 15rpx; }
.empty { padding: 30rpx; color: #818589; text-align: center; }
</style>
