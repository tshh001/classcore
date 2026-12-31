<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { computed, reactive, ref } from 'vue'
import { AI_REQUEST_TIMEOUT, api } from '../services/api'
import { chooseAiImage } from '../services/ai-image'
import { canManageCourse, hasPermission, notifyError, requireSession } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'
import { navigate } from '../services/router'

const courseId = ref('')
const availableCoursePage = usePagedList()
const quizPage = usePagedList()
const wrongQuestionPage = usePagedList()
const paperPage = usePagedList()
const availableCourses = availableCoursePage.items
const courseHasMore = availableCoursePage.hasMore
const courseLoading = availableCoursePage.loading
const courseTotal = availableCoursePage.total
const quizzes = quizPage.items
const quizHasMore = quizPage.hasMore
const quizLoading = quizPage.loading
const quizTotal = quizPage.total
const attemptPages = reactive({})
const quizStatistics = reactive({})
const wrongFilters = ref({ knowledgePoints: [], quizzes: [] })
const wrongQuizId = ref('')
const wrongKnowledgePointId = ref('')
const activityDefaults = ref({ defaultActivityMinutes: 60, reminderMinutesBefore: 10 })
const gradeCorrectionRequests = ref([])
const wrongQuestions = wrongQuestionPage.items
const wrongHasMore = wrongQuestionPage.hasMore
const wrongLoading = wrongQuestionPage.loading
const showWrongQuestions = ref(false)
const papers = paperPage.items
const paperHasMore = paperPage.hasMore
const paperLoading = paperPage.loading
const course = ref(null)
const creating = ref(false)
const editingQuizId = ref('')
const title = ref('')
const paperIndex = ref(-1)
const duration = ref('')
const maxAttempts = ref('1')
const startsAt = ref('')
const endsAt = ref('')
const aiEnabled = ref(false)
const allowLateSubmission = ref(false)
const aiPanelOpen = ref(false)
const aiQuestion = ref('')
const aiImage = ref(null)
const aiAnswer = ref(null)
const aiLoading = ref(false)
const weaknessLoading = ref(false)
const weaknessResult = ref(null)
const isManager = computed(() => canManageCourse(course.value, 'assessment.manage'))
const currentRoles = computed(() => (uni.getStorageSync('currentUser') || {}).roles || [])
const isAdmin = computed(() => currentRoles.value.includes('admin'))
const isStudent = computed(() => currentRoles.value.includes('student') && !isAdmin.value)
const canUseAi = computed(() => !isAdmin.value
  && hasPermission('menu.ai')
  && hasPermission('ai.use'))
const canTeachAi = computed(() => !isAdmin.value
  && hasPermission('menu.ai')
  && hasPermission('ai.teach'))
const wrongQuizOptions = computed(() => [{ id: '', title: '全部测验' }, ...(wrongFilters.value.quizzes || [])])
const wrongKnowledgeOptions = computed(() => [{ id: '', name: '全部知识点' }, ...(wrongFilters.value.knowledgePoints || [])])
const selectedWrongQuiz = computed(() => wrongQuizOptions.value.find(item => item.id === wrongQuizId.value))
const selectedWrongKnowledge = computed(() => wrongKnowledgeOptions.value.find(item => item.id === wrongKnowledgePointId.value))

function wrongQuizTitle(quizId) {
  return wrongFilters.value.quizzes?.find(item => item.id === quizId)?.title || '测验'
}

function wrongKnowledgeNames(ids) {
  const names = (ids || []).map(id => wrongFilters.value.knowledgePoints?.find(item => item.id === id)?.name)
    .filter(Boolean)
  return names.join('、')
}

onLoad(options => {
  courseId.value = options.courseId || ''
  if (!courseId.value) loadCourses()
})
onShow(load)

async function loadCourses(reset = true) {
  if (!requireSession()) return
  try {
    await availableCoursePage.load((pageNum, pageSize) => api.get(pagedUrl('/courses', pageNum, pageSize)), reset)
  } catch (error) { notifyError(error) }
}

async function loadWrongFilters() {
  try {
    wrongFilters.value = await api.get(`/courses/${encodeURIComponent(courseId.value)}/wrong-questions/mine/filters`)
  } catch (error) { notifyError(error) }
}

async function loadWrongQuestions(reset = true) {
  await wrongQuestionPage.load((pageNum, pageSize) => api.get(pagedUrl(
    `/courses/${encodeURIComponent(courseId.value)}/wrong-questions/mine`,
    pageNum,
    pageSize,
    { quizId: wrongQuizId.value, knowledgePointId: wrongKnowledgePointId.value }
  )), reset)
}

async function toggleWrongQuestions() {
  if (showWrongQuestions.value) {
    showWrongQuestions.value = false
    return
  }
  try {
    await loadWrongFilters()
    await loadWrongQuestions(true)
    showWrongQuestions.value = true
  } catch (error) { notifyError(error) }
}

async function applyWrongFilters() {
  try {
    await loadWrongQuestions(true)
    showWrongQuestions.value = true
  } catch (error) { notifyError(error) }
}

async function load(reset = true) {
  if (!courseId.value || !requireSession()) return
  try {
    const [_, courseInfo] = await Promise.all([
      quizPage.load((pageNum, pageSize) => api.get(pagedUrl(
        `/courses/${encodeURIComponent(courseId.value)}/quizzes`,
        pageNum,
        pageSize
      )), reset),
      api.get(`/courses/${encodeURIComponent(courseId.value)}`)
    ])
    course.value = courseInfo
    if (isManager.value) {
      const [requests, defaults] = await Promise.all([
        api.get(pagedUrl('/teacher/grade-corrections', 1, 100, {
          courseId: courseId.value,
          status: 'PENDING'
        })),
        api.get('/settings/activity-defaults').catch(() => null)
      ])
      gradeCorrectionRequests.value = requests?.data || []
      if (defaults) activityDefaults.value = defaults
    } else {
      gradeCorrectionRequests.value = []
    }
  } catch (error) { notifyError(error) }
}

async function beginCreate() {
  if (creating.value) {
    creating.value = false
    editingQuizId.value = ''
    return
  }
  resetQuizForm()
  if (activityDefaults.value.defaultActivityMinutes) {
    duration.value = String(activityDefaults.value.defaultActivityMinutes)
  }
  creating.value = !creating.value
  if (!creating.value || papers.value.length) return
  try {
    await paperPage.load((pageNum, pageSize) => api.get(pagedUrl('/papers', pageNum, pageSize)), true)
  } catch (error) { notifyError(error) }
}

async function beginEdit(quiz) {
  try {
    if (!papers.value.length) {
      await paperPage.load((pageNum, pageSize) => api.get(pagedUrl('/papers', pageNum, pageSize)), true)
    }
    let pagesLoaded = 0
    while (paperHasMore.value && pagesLoaded < 100 && !papers.value.some(paper => paper.id === quiz.paperId)) {
      await loadMorePapers()
      pagesLoaded++
    }
    const index = papers.value.findIndex(paper => paper.id === quiz.paperId)
    if (index < 0) return uni.showToast({ title: '原试卷当前不可用，无法编辑测验', icon: 'none' })
    editingQuizId.value = quiz.id
    title.value = quiz.title || ''
    paperIndex.value = index
    duration.value = quiz.durationMinutes ? String(quiz.durationMinutes) : ''
    maxAttempts.value = quiz.maxAttempts == null ? '' : String(quiz.maxAttempts)
    startsAt.value = quiz.startsAt || ''
    endsAt.value = quiz.endsAt || ''
    aiEnabled.value = Boolean(quiz.aiEnabled)
    allowLateSubmission.value = Boolean(quiz.allowLateSubmission)
    creating.value = true
  } catch (error) { notifyError(error) }
}

async function loadMoreWrongQuestions() {
  try {
    await loadWrongQuestions(false)
  } catch (error) { notifyError(error) }
}

async function loadMorePapers() {
  try {
    await paperPage.load((pageNum, pageSize) => api.get(pagedUrl('/papers', pageNum, pageSize)))
  } catch (error) { notifyError(error) }
}

async function createQuiz() {
  const paper = papers.value[paperIndex.value]
  if (!title.value.trim() || !paper) {
    return uni.showToast({ title: '请填写标题并选择试卷', icon: 'none' })
  }
  try {
    const payload = {
      title: title.value.trim(),
      paperId: paper.id,
      durationMinutes: duration.value ? Number(duration.value) : null,
      maxAttempts: maxAttempts.value ? Number(maxAttempts.value) : null,
      startsAt: startsAt.value || null,
      endsAt: endsAt.value || null,
      aiEnabled: aiEnabled.value,
      allowLateSubmission: allowLateSubmission.value
    }
    if (editingQuizId.value) {
      await api.put(`/quizzes/${encodeURIComponent(editingQuizId.value)}`, payload)
    } else {
      await api.post(`/courses/${encodeURIComponent(courseId.value)}/quizzes`, payload)
    }
    const wasEditing = Boolean(editingQuizId.value)
    resetQuizForm()
    creating.value = false
    await load()
    uni.showToast({ title: wasEditing ? '测验草稿已更新' : '测验草稿已创建', icon: 'success' })
  } catch (error) { notifyError(error) }
}

function resetQuizForm() {
  editingQuizId.value = ''
  title.value = ''
  paperIndex.value = -1
  duration.value = ''
  maxAttempts.value = '1'
  startsAt.value = ''
  endsAt.value = ''
  aiEnabled.value = false
  allowLateSubmission.value = false
}

async function askCourseAi() {
  if ((!aiQuestion.value.trim() && !aiImage.value) || aiLoading.value) return
  aiLoading.value = true
  try {
    aiAnswer.value = await api.post('/ai/answer', {
      courseId: courseId.value,
      question: aiQuestion.value.trim(),
      includeMaterials: true,
      imageBase64: aiImage.value?.base64 || null,
      imageMimeType: aiImage.value?.mimeType || null
    }, AI_REQUEST_TIMEOUT)
  } catch (error) { notifyError(error) }
  finally { aiLoading.value = false }
}

function removeCourseAiImage() {
  aiImage.value = null
  aiAnswer.value = null
}

async function chooseCourseAiImage() {
  try {
    aiImage.value = await chooseAiImage()
    aiAnswer.value = null
  } catch (error) {
    if (error?.errMsg?.includes('cancel')) return
    notifyError(error)
  }
}

async function analyzeWeaknesses(generatePractice = false) {
  if (weaknessLoading.value) return
  weaknessLoading.value = true
  try {
    weaknessResult.value = await api.post(`/ai/courses/${encodeURIComponent(courseId.value)}/weaknesses`, {
      generatePractice
    }, AI_REQUEST_TIMEOUT)
  } catch (error) { notifyError(error) }
  finally { weaknessLoading.value = false }
}

async function publish(quiz) {
  try {
    await api.post(`/quizzes/${encodeURIComponent(quiz.id)}/publish`)
    await load()
    uni.showToast({ title: '测验已发布', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function endQuiz(quiz) {
  try {
    await api.post(`/quizzes/${encodeURIComponent(quiz.id)}/end`)
    await load()
  } catch (error) { notifyError(error) }
}

async function toggleLateSubmission(quiz) {
  try {
    await api.put(`/quizzes/${encodeURIComponent(quiz.id)}/late-submission`, {
      enabled: !quiz.allowLateSubmission
    })
    await load()
    uni.showToast({ title: quiz.allowLateSubmission ? '已关闭补交' : '已允许补交', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function publishResults(quiz) {
  try {
    await api.post(`/quizzes/${encodeURIComponent(quiz.id)}/publish-results`)
    await load()
    uni.showToast({ title: '成绩已公布', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function toggleQuizStatistics(quiz) {
  if (quizStatistics[quiz.id]) {
    delete quizStatistics[quiz.id]
    return
  }
  try {
    quizStatistics[quiz.id] = await api.get(`/quizzes/${encodeURIComponent(quiz.id)}/statistics`)
  } catch (error) { notifyError(error) }
}

async function toggleAttempts(quiz) {
  if (attemptPages[quiz.id]) {
    delete attemptPages[quiz.id]
    return
  }
  attemptPages[quiz.id] = { items: [], pageNum: 0, total: 0, loading: false }
  await loadAttempts(quiz)
}

async function loadAttempts(quiz) {
  const pageState = attemptPages[quiz.id]
  if (!pageState || pageState.loading || (pageState.pageNum > 0 && pageState.pageNum * 20 >= pageState.total)) return
  const nextPage = pageState.pageNum + 1
  pageState.loading = true
  try {
    const result = await api.get(pagedUrl(`/quizzes/${encodeURIComponent(quiz.id)}/attempts`, nextPage, 20))
    const items = Array.isArray(result?.data) ? result.data : []
    pageState.items = pageState.pageNum ? pageState.items.concat(items) : items
    pageState.total = Number.isFinite(Number(result?.total)) ? Number(result.total) : pageState.items.length
    pageState.pageNum = nextPage
  } catch (error) { notifyError(error) }
  finally { pageState.loading = false }
}

function openGrading(quiz, attempt) {
  navigate('quizAttempt', { quizId: quiz.id, attemptId: attempt.id, grade: 1 })
}

function openGradeCorrection(request) {
  navigate('quizAttempt', {
    quizId: request.quizId,
    attemptId: request.attemptId,
    grade: 1,
    correctionRequestId: request.id
  })
}

async function start(quiz) {
  try {
    const started = await api.post(`/quizzes/${encodeURIComponent(quiz.id)}/attempts`)
    navigate('quizAttempt', { attemptId: started.attempt.id, quizId: quiz.id })
  } catch (error) { notifyError(error) }
}

function openResults(quiz) {
  navigate('quizAttempt', { quizId: quiz.id, results: 1 })
}

function selectCourse(course) {
  courseId.value = course.id
  load()
}

function label(status) {
  return ({ DRAFT: '草稿', PUBLISHED: '待开始', IN_PROGRESS: '进行中', ENDED: '已结束' })[status] || status
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell quiz-page">
    <view class="quiz-masthead">
      <view class="eyebrow">PRACTICE / REFLECTION</view>
      <text class="display-title">让理解，<text>更进一步。</text></text>
      <text class="subtitle">每一次练习，都是一次清晰的回望。</text>
      <view class="masthead-mark">✳</view>
    </view>
    <template v-if="!courseId">
      <text class="section-title">选择一门课程</text>
      <view v-for="course in availableCourses" :key="course.id" data-testid="quiz-course-choice" class="surface course-choice" @tap="selectCourse(course)">
        <view><text class="bank-title">{{ course.name }}</text><text class="muted">{{ course.semester }}</text></view><text class="arrow">↗</text>
      </view>
      <view v-if="!availableCourses.length" class="surface empty">还没有可用课程。</view>
      <view class="pagination-control">
        <button v-if="courseHasMore" class="secondary-button" :loading="courseLoading" @tap="loadCourses(false)">加载更多课程</button>
        <text v-else>已显示 {{ availableCourses.length }} / {{ courseTotal }} 门课程</text>
      </view>
    </template>
    <template v-else>
    <view v-if="isManager" class="bank-link surface" @tap="navigate('questionBank', { courseId })">
      <view><text class="bank-title">题库与试卷</text><text class="muted">管理题目，组织练习</text></view><text class="arrow">↗</text>
    </view>
    <view v-if="isManager && gradeCorrectionRequests.length" class="surface correction-inbox">
      <text class="section-title">待处理成绩更正</text>
      <view v-for="request in gradeCorrectionRequests" :key="request.id" class="correction-request">
        <text class="bank-title">{{ request.quizTitle }} · {{ request.studentName || request.studentId }}</text>
        <text class="muted">{{ request.reason }}</text>
        <button class="secondary-button" @tap="openGradeCorrection(request)">核验并更正成绩</button>
      </view>
    </view>
    <view class="quiz-list">
      <view v-for="(quiz, index) in quizzes" :key="quiz.id" data-testid="quiz-card" class="surface quiz-card">
        <view class="quiz-card-top"><text class="quiz-index">SESSION / {{ String(index + 1).padStart(2, '0') }}</text><text class="quiz-status">{{ label(quiz.status) }}</text></view>
        <text class="quiz-title">{{ quiz.title }}</text>
        <text v-if="quiz.aiEnabled && canUseAi" class="ai-badge">AI 辅助已开放</text>
        <view class="quiz-meta"><text class="quiz-duration">{{ quiz.durationMinutes ? `${quiz.durationMinutes} 分钟` : '不限时' }}</text><text class="quiz-time">{{ quiz.startsAt || '开放时间未设置' }}</text></view>
        <view class="quiz-actions">
          <button v-if="isManager && quiz.status === 'DRAFT'" class="secondary-button" @tap="beginEdit(quiz)">编辑草稿</button>
          <button v-if="isManager && quiz.status === 'DRAFT'" data-testid="quiz-publish" class="primary-button" @tap="publish(quiz)">发布测验</button>
          <button v-else-if="!isManager && (quiz.status === 'PUBLISHED' || quiz.status === 'IN_PROGRESS')" data-testid="quiz-enter" class="primary-button" @tap="start(quiz)">进入测验</button>
          <button v-if="!isManager && quiz.status === 'ENDED' && quiz.allowLateSubmission && !quiz.resultsPublished" class="primary-button" @tap="start(quiz)">补交作答</button>
          <button v-if="isManager && ['PUBLISHED', 'IN_PROGRESS', 'ENDED'].includes(quiz.status) && !quiz.resultsPublished" class="secondary-button" @tap="toggleLateSubmission(quiz)">{{ quiz.allowLateSubmission ? '关闭补交' : '允许补交' }}</button>
          <button v-if="isManager && quiz.status === 'IN_PROGRESS'" data-testid="quiz-end" class="secondary-button" @tap="endQuiz(quiz)">结束测验</button>
          <button v-if="isManager && quiz.status === 'ENDED' && !quiz.resultsPublished" data-testid="quiz-end" class="secondary-button" @tap="endQuiz(quiz)">收口未完成作答</button>
          <button v-if="isManager && quiz.status !== 'DRAFT'" data-testid="quiz-attempts-toggle" class="secondary-button" @tap="toggleAttempts(quiz)">{{ attemptPages[quiz.id] ? '收起作答' : '查看作答进度' }}</button>
          <button v-if="isManager && quiz.status !== 'DRAFT'" class="secondary-button" @tap="toggleQuizStatistics(quiz)">{{ quizStatistics[quiz.id] ? '收起统计' : '测验统计' }}</button>
          <button v-if="isManager && quiz.status === 'ENDED' && !quiz.resultsPublished" data-testid="quiz-results-publish" class="secondary-button" @tap="publishResults(quiz)">公布成绩</button>
          <button v-if="!isManager && quiz.status === 'ENDED' && quiz.resultsPublished" class="secondary-button" @tap="openResults(quiz)">查看成绩</button>
        </view>
        <view v-if="quizStatistics[quiz.id]" class="quiz-statistics">
          <view class="statistics-grid">
            <view class="stat-item"><text>参与人数</text><strong>{{ quizStatistics[quiz.id].participantCount ?? 0 }}</strong></view>
            <view class="stat-item"><text>已提交</text><strong>{{ quizStatistics[quiz.id].submittedCount ?? 0 }}</strong></view>
            <view class="stat-item"><text>已批改</text><strong>{{ quizStatistics[quiz.id].gradedCount ?? 0 }}</strong></view>
            <view class="stat-item"><text>平均分</text><strong>{{ quizStatistics[quiz.id].averageScore ?? 0 }}</strong></view>
          </view>
          <view v-if="quizStatistics[quiz.id].questions?.length" class="question-statistics">
            <view v-for="(item, questionIndex) in quizStatistics[quiz.id].questions" :key="item.questionId" class="question-stat-row">
              <text>第 {{ questionIndex + 1 }} 题 · 正确率 {{ item.correctRate ?? 0 }}%</text>
              <text>{{ item.correctCount ?? 0 }} / {{ item.answeredCount ?? 0 }} 人答对</text>
            </view>
          </view>
        </view>
        <view v-if="attemptPages[quiz.id]" class="attempt-list">
          <view v-for="attempt in attemptPages[quiz.id].items" :key="attempt.id" data-testid="quiz-attempt-row" class="attempt-row">
            <view><text class="attempt-name">{{ attempt.studentName || '学生' }}</text><text class="attempt-meta">第 {{ attempt.attemptNo }} 次 · {{ attempt.status }}</text></view>
            <text v-if="['SUBMITTED', 'PENDING_GRADING', 'GRADED'].includes(attempt.status)" data-testid="quiz-grade-open" class="grade-action" @tap="openGrading(quiz, attempt)">查看 / 批改</text>
          </view>
          <text v-if="!attemptPages[quiz.id].items.length && !attemptPages[quiz.id].loading" class="muted">目前没有作答记录。</text>
          <view class="pagination-control">
            <button v-if="attemptPages[quiz.id].pageNum * 20 < attemptPages[quiz.id].total" class="secondary-button" :loading="attemptPages[quiz.id].loading" @tap="loadAttempts(quiz)">加载更多作答</button>
            <text v-else>已显示 {{ attemptPages[quiz.id].items.length }} / {{ attemptPages[quiz.id].total }} 条</text>
          </view>
        </view>
      </view>
    </view>
    <view v-if="!quizzes.length" class="empty surface">还没有测验安排。</view>
    <view class="pagination-control">
      <button v-if="quizHasMore" class="secondary-button" :loading="quizLoading" @tap="load(false)">加载更多测验</button>
      <text v-else>已显示 {{ quizzes.length }} / {{ quizTotal }} 场测验</text>
    </view>
    <button v-if="!isManager" class="secondary-button wrong-toggle" @tap="toggleWrongQuestions">{{ showWrongQuestions ? '收起错题' : '错题回顾' }}</button>
    <button v-if="canUseAi" data-testid="course-ai-toggle" class="secondary-button wrong-toggle" @tap="aiPanelOpen = !aiPanelOpen">{{ aiPanelOpen ? '收起课程 AI' : '课程 AI 助教' }}</button>
    <view v-if="aiPanelOpen && canUseAi" class="ai-panel">
      <view class="ai-heading">
        <text class="form-title">把题目交给课程 AI</text>
        <text class="ai-hint">可以描述问题，也可以直接拍下题目</text>
      </view>
      <textarea v-model="aiQuestion" data-testid="course-ai-question" class="ai-input" placeholder="输入课程问题，或只上传题目照片进行识别和解答" maxlength="6000" />
      <view v-if="aiImage" class="ai-image-preview">
        <image class="ai-question-image" :src="aiImage.previewUrl" mode="aspectFit" />
        <text class="ai-image-type">{{ aiImage.mimeType }}</text>
        <text class="ai-image-remove" @tap="removeCourseAiImage">移除图片</text>
      </view>
      <view class="ai-actions">
        <button data-testid="course-ai-image" class="secondary-button" :disabled="aiLoading" @tap="chooseCourseAiImage">{{ aiImage ? '更换图片' : '拍照 / 选图' }}</button>
        <button data-testid="course-ai-submit" class="primary-button" :loading="aiLoading" :disabled="aiLoading || (!aiQuestion.trim() && !aiImage)" @tap="askCourseAi">{{ aiImage && !aiQuestion.trim() ? '拍题求解' : '询问 AI' }}</button>
      </view>
      <text v-if="aiAnswer?.answer" data-testid="course-ai-answer" class="ai-answer">{{ aiAnswer.answer }}</text>
      <text v-if="aiAnswer?.materialSources?.length" class="ai-sources">参考资料：{{ aiAnswer.materialSources.join('、') }}</text>
      <template v-if="isStudent">
        <view class="ai-divider" />
        <text class="form-title">学习短板</text>
        <view class="ai-actions">
          <button class="secondary-button" :loading="weaknessLoading" @tap="analyzeWeaknesses(false)">分析短板</button>
          <button class="secondary-button" :loading="weaknessLoading" @tap="analyzeWeaknesses(true)">分析并生成练习</button>
        </view>
        <text v-if="weaknessResult?.analysis" class="ai-answer">{{ weaknessResult.analysis }}</text>
      </template>
    </view>
    <view v-if="showWrongQuestions" class="wrong-list">
      <view class="surface wrong-filters">
        <picker :range="wrongQuizOptions" range-key="title" :value="Math.max(0, wrongQuizOptions.findIndex(item => item.id === wrongQuizId))" @change="wrongQuizId = wrongQuizOptions[Number($event.detail.value)]?.id || ''; applyWrongFilters()">
          <view class="filter-picker">所属测验：{{ selectedWrongQuiz?.title || '全部测验' }}⌄</view>
        </picker>
        <picker :range="wrongKnowledgeOptions" range-key="name" :value="Math.max(0, wrongKnowledgeOptions.findIndex(item => item.id === wrongKnowledgePointId))" @change="wrongKnowledgePointId = wrongKnowledgeOptions[Number($event.detail.value)]?.id || ''; applyWrongFilters()">
          <view class="filter-picker">知识点：{{ selectedWrongKnowledge?.name || '全部知识点' }}⌄</view>
        </picker>
      </view>
      <view v-for="(question, index) in wrongQuestions" :key="question.questionId" class="surface wrong-card">
        <text class="question-index">WRONG QUESTION 0{{ index + 1 }}</text>
        <text class="wrong-source">{{ wrongQuizTitle(question.quizId) }}<template v-if="wrongKnowledgeNames(question.knowledgePointIds)"> · {{ wrongKnowledgeNames(question.knowledgePointIds) }}</template></text>
        <text class="wrong-stem">{{ question.stem }}</text>
        <text v-if="question.answer?.length" class="wrong-answer">你的答案：{{ question.answer.join('、') }}</text>
        <text v-if="question.analysis" class="wrong-answer">解析：{{ question.analysis }}</text>
      </view>
      <view v-if="!wrongQuestions.length" class="surface empty">还没有错题，继续保持。</view>
      <view class="pagination-control">
        <button v-if="wrongHasMore" class="secondary-button" :loading="wrongLoading" @tap="loadMoreWrongQuestions">加载更多错题</button>
      </view>
    </view>

    <button v-if="isManager" data-testid="quiz-create-toggle" class="primary-button create-toggle" @tap="beginCreate">{{ creating ? '收起' : '＋ 创建测验' }}</button>
    <view v-if="creating" class="surface create-card">
      <text class="form-title">{{ editingQuizId ? '编辑测验草稿' : '新建测验草稿' }}</text>
      <input v-model="title" data-testid="quiz-title" class="form-input" placeholder="测验名称" maxlength="200" />
      <picker :range="papers" range-key="name" @change="paperIndex = Number($event.detail.value)">
        <view data-testid="quiz-paper-picker" class="form-input picker-value">{{ paperIndex >= 0 ? papers[paperIndex]?.name : '选择一份试卷' }}</view>
      </picker>
      <view class="pagination-control">
        <button v-if="paperHasMore" class="secondary-button" :loading="paperLoading" @tap="loadMorePapers">加载更多试卷</button>
      </view>
      <input v-model="duration" data-testid="quiz-duration" class="form-input" type="number" placeholder="作答时长（分钟，可留空）" />
      <text class="muted">平台默认 {{ activityDefaults.defaultActivityMinutes || 60 }} 分钟；活动开始前 {{ activityDefaults.reminderMinutesBefore ?? 10 }} 分钟提醒学生。</text>
      <input v-model="maxAttempts" data-testid="quiz-attempt-limit" class="form-input" type="number" placeholder="最多作答次数（留空不限）" />
      <input v-model="startsAt" class="form-input" placeholder="开始时间（可选，YYYY-MM-DDTHH:mm:ss）" />
      <input v-model="endsAt" class="form-input" placeholder="截止时间（可选，YYYY-MM-DDTHH:mm:ss）" />
      <view v-if="canTeachAi" class="switch-row">
        <view><text class="switch-title">允许学生使用 AI 辅助</text><text class="muted">仅对本测验生效，关闭时学生答题页不显示 AI。</text></view>
        <switch :checked="aiEnabled" color="#576470" @change="aiEnabled = $event.detail.value" />
      </view>
      <view class="switch-row">
        <view><text class="switch-title">允许截止后补交</text><text class="muted">补交阶段额外允许一次作答；公布成绩后关闭。</text></view>
        <switch :checked="allowLateSubmission" color="#576470" @change="allowLateSubmission = $event.detail.value" />
      </view>
      <button data-testid="quiz-save-draft" class="primary-button" @tap="createQuiz">保存草稿</button>
      <text v-if="!papers.length" class="muted">没有可用试卷，请先在题库中创建试卷。</text>
    </view>
    </template>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.quiz-page { padding-top: 42rpx; }
.quiz-masthead { position: relative; overflow: hidden; margin: 0 -12rpx 22rpx; padding: 26rpx 24rpx 30rpx; border-radius: 26rpx 26rpx 26rpx 7rpx; background: #dfe3e7; }
.quiz-masthead .display-title { position: relative; z-index: 1; max-width: 510rpx; margin: 13rpx 0 8rpx; font-size: 42rpx; }
.quiz-masthead .display-title text { color: #5a758e; }
.subtitle { position: relative; z-index: 1; display: block; max-width: 480rpx; margin-top: 0; color: #72767a; font-size: 20rpx; line-height: 1.6; }
.masthead-mark { position: absolute; right: 13rpx; bottom: -27rpx; color: rgba(74, 84, 93, .08); font-size: 180rpx; line-height: 1; }
.section-title { display: block; margin: 22rpx 0 12rpx; color: var(--brand); font: 500 26rpx Georgia, serif; }
.course-choice { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12rpx; padding: 18rpx; border-radius: 20rpx 20rpx 20rpx 6rpx; }
.bank-title { display: block; color: var(--ink); font-size: 21rpx; font-weight: 600; }
.course-choice .muted { display: block; margin-top: 6rpx; color: var(--muted); font-size: 17rpx; }
.bank-link { display: flex; align-items: center; justify-content: space-between; margin: 22rpx 0; padding: 18rpx 20rpx; border-radius: 18rpx 18rpx 18rpx 6rpx; background: #dfe4e8; }
.bank-title { display: block; color: var(--brand); font-size: 22rpx; font-weight: 600; }
.bank-link .muted { display: block; margin-top: 7rpx; color: var(--muted); font-size: 18rpx; }
.arrow { color: var(--secondary); font-size: 30rpx; }
.quiz-list { display: flex; flex-direction: column; gap: 13rpx; margin-top: 22rpx; }
.quiz-card { position: relative; overflow: hidden; padding: 21rpx; border-radius: 19rpx 19rpx 19rpx 6rpx; }
.correction-inbox { margin: 14rpx 0; padding: 18rpx; }
.correction-request { padding: 12rpx 0; border-top: 1rpx solid #dce2e8; }
.correction-request .secondary-button { margin-top: 9rpx; }
.quiz-card::before { position: absolute; top: 0; bottom: 0; left: 0; width: 5rpx; background: #828b93; content: ""; }
.quiz-card:nth-child(3n + 2)::before { background: #6f8aa3; }
.quiz-card:nth-child(3n + 3)::before { background: #7891a9; }
.quiz-card-top, .quiz-meta { display: flex; align-items: center; justify-content: space-between; }
.quiz-index { color: #8d9195; font: 14rpx Georgia, serif; letter-spacing: 1rpx; }
.quiz-status { padding: 6rpx 11rpx; border-radius: 18rpx; background: #e1e5e9; color: #636c75; font-size: 15rpx; }
.ai-badge { display: inline-block; margin-bottom: 12rpx; padding: 5rpx 10rpx; border-radius: 12rpx; background: #e7ebee; color: #495967; font-size: 16rpx; }
.quiz-duration, .quiz-time { color: var(--muted); font-size: 16rpx; }
.quiz-duration { padding: 7rpx 10rpx; border-radius: 10rpx; background: #e9edf1; }
.quiz-time { max-width: 65%; text-align: right; }
.quiz-title { display: block; margin: 19rpx 0 15rpx; color: var(--ink); font: 500 29rpx/1.4 Georgia, serif; }
.quiz-actions { display: flex; gap: 10rpx; margin-top: 18rpx; }
.quiz-actions button { min-height: 66rpx; flex: 1; font-size: 20rpx; }
.ai-panel { margin: 18rpx 0; padding: 20rpx 0; border-top: 1rpx solid #dce2e7; }
.ai-heading { display: flex; flex-direction: column; gap: 5rpx; }
.ai-hint { color: #718496; font-size: 17rpx; }
.ai-input { box-sizing: border-box; width: 100%; min-height: 150rpx; margin: 14rpx 0 8rpx; padding: 14rpx 0; border: 0; border-bottom: 1rpx solid #cbd4dc; border-radius: 0; background: transparent; color: #354553; font-size: 20rpx; line-height: 1.6; }
.ai-image-preview { display: flex; align-items: center; gap: 12rpx; margin: 12rpx 0; }
.ai-question-image { width: 150rpx; height: 120rpx; background: #e5eaef; }
.ai-image-type, .ai-image-remove { color: #718496; font-size: 16rpx; }
.ai-image-remove { margin-left: auto; padding: 10rpx; color: #8f5350; }
.ai-answer { display: block; margin-top: 18rpx; padding: 4rpx 0 4rpx 16rpx; border-left: 3rpx solid #6a86a0; color: #354553; font-size: 20rpx; line-height: 1.7; white-space: pre-wrap; }
.ai-sources { display: block; margin-top: 10rpx; color: #878b8f; font-size: 16rpx; }
.ai-divider { height: 1rpx; margin: 22rpx 0; background: #e0e4e7; }
.ai-actions { display: flex; gap: 10rpx; }
.ai-actions button { flex: 1; }
.switch-row { display: flex; align-items: center; justify-content: space-between; gap: 20rpx; margin: 14rpx 0; padding: 15rpx; border-radius: 12rpx; background: #f1f4f6; }
.switch-title { display: block; margin-bottom: 5rpx; color: #464d53; font-size: 20rpx; font-weight: 600; }
.quiz-statistics { margin-top: 16rpx; padding-top: 12rpx; border-top: 1rpx solid rgba(48, 54, 59, .1); }
.statistics-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10rpx; }
.stat-item { padding: 12rpx; border-radius: 10rpx; background: #eff2f5; }
.stat-item text, .stat-item strong { display: block; }
.stat-item text { color: var(--muted); font-size: 16rpx; }
.stat-item strong { margin-top: 4rpx; color: var(--brand); font-size: 25rpx; }
.question-statistics { margin-top: 12rpx; }
.question-stat-row { display: flex; justify-content: space-between; gap: 12rpx; padding: 8rpx 0; border-top: 1rpx solid #e4e8ec; color: #5f6366; font-size: 17rpx; }
.attempt-list { margin-top: 16rpx; padding-top: 12rpx; border-top: 1rpx solid rgba(48, 54, 59, .1); }
.attempt-row { display: flex; align-items: center; justify-content: space-between; padding: 10rpx 0; }
.attempt-name, .attempt-meta { display: block; }
.attempt-name { color: var(--ink); font-size: 18rpx; }
.attempt-meta { margin-top: 4rpx; color: var(--muted); font-size: 15rpx; }
.grade-action { color: var(--secondary); font-size: 17rpx; }
.wrong-toggle { margin-top: 18rpx; }
.wrong-list { margin-top: 14rpx; }
.wrong-filters { display: flex; gap: 12rpx; margin-bottom: 12rpx; }
.wrong-filters picker { flex: 1; min-width: 0; }
.filter-picker { padding: 14rpx 16rpx; border: 1rpx solid #dadfe3; border-radius: 12rpx; background: #fcfdfd; color: #5c6268; font-size: 18rpx; }
.wrong-source { display: block; margin-top: 6rpx; color: #7b8084; font-size: 16rpx; }
.wrong-card { margin-bottom: 12rpx; padding: 18rpx; border-radius: 20rpx 20rpx 20rpx 6rpx; }
.question-index { color: var(--secondary); font-size: 16rpx; letter-spacing: 1rpx; }
.wrong-stem { display: block; margin: 10rpx 0; color: var(--ink); font-size: 20rpx; line-height: 1.5; }
.wrong-answer { display: block; margin-top: 7rpx; color: var(--muted); font-size: 17rpx; line-height: 1.45; }
.empty { margin-top: 18rpx; padding: 40rpx; color: var(--muted); text-align: center; }
.create-toggle { margin-top: 22rpx; }
.create-card { margin-top: 14rpx; padding: 20rpx; border-radius: 22rpx 22rpx 22rpx 6rpx; }
.form-title { display: block; margin-bottom: 12rpx; color: var(--brand); font-size: 23rpx; font-weight: 600; }
.picker-value { display: flex; align-items: center; color: #73787c; }
.create-card .primary-button { margin-bottom: 14rpx; }
.create-card .muted { color: #8d9195; font-size: 17rpx; }
</style>
