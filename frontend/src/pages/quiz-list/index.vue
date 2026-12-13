<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { computed, ref } from 'vue'
import { api } from '../../services/api'
import { notifyError, pageData, requireSession, userRoles } from '../../services/format'

const courseId = ref('')
const availableCourses = ref([])
const quizzes = ref([])
const attemptsByQuiz = ref({})
const wrongQuestions = ref([])
const showWrongQuestions = ref(false)
const papers = ref([])
const course = ref(null)
const creating = ref(false)
const title = ref('')
const paperIndex = ref(-1)
const duration = ref('')
const isManager = computed(() => {
  const user = uni.getStorageSync('currentUser') || {}
  return userRoles().includes('admin') || course.value?.teacherId === user.id
})

onLoad(options => {
  courseId.value = options.courseId || ''
  if (!courseId.value) loadCourses()
})
onShow(load)

async function loadCourses() {
  if (!requireSession()) return
  try {
    availableCourses.value = pageData(await api.get('/courses?pageNum=1&pageSize=50'))
  } catch (error) { notifyError(error) }
}

async function toggleWrongQuestions() {
  if (showWrongQuestions.value) {
    showWrongQuestions.value = false
    return
  }
  try {
    wrongQuestions.value = pageData(await api.get(`/courses/${encodeURIComponent(courseId.value)}/wrong-questions/mine?pageNum=1&pageSize=50`))
    showWrongQuestions.value = true
  } catch (error) { notifyError(error) }
}

async function load() {
  if (!courseId.value || !requireSession()) return
  try {
    const [quizPage, courseInfo] = await Promise.all([
      api.get(`/courses/${encodeURIComponent(courseId.value)}/quizzes?pageNum=1&pageSize=50`),
      api.get(`/courses/${encodeURIComponent(courseId.value)}`)
    ])
    quizzes.value = pageData(quizPage)
    course.value = courseInfo
  } catch (error) { notifyError(error) }
}

async function beginCreate() {
  creating.value = !creating.value
  if (!creating.value || papers.value.length) return
  try {
    papers.value = pageData(await api.get('/papers?pageNum=1&pageSize=50'))
  } catch (error) { notifyError(error) }
}

async function createQuiz() {
  const paper = papers.value[paperIndex.value]
  if (!title.value.trim() || !paper) {
    return uni.showToast({ title: '请填写标题并选择试卷', icon: 'none' })
  }
  try {
    await api.post(`/courses/${encodeURIComponent(courseId.value)}/quizzes`, {
      title: title.value.trim(),
      paperId: paper.id,
      durationMinutes: duration.value ? Number(duration.value) : null,
      maxAttempts: 1
    })
    title.value = ''
    duration.value = ''
    paperIndex.value = -1
    creating.value = false
    await load()
    uni.showToast({ title: '测验草稿已创建', icon: 'success' })
  } catch (error) { notifyError(error) }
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

async function publishResults(quiz) {
  try {
    await api.post(`/quizzes/${encodeURIComponent(quiz.id)}/publish-results`)
    await load()
    uni.showToast({ title: '成绩已公布', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function toggleAttempts(quiz) {
  if (attemptsByQuiz.value[quiz.id]) {
    delete attemptsByQuiz.value[quiz.id]
    return
  }
  try {
    const page = await api.get(`/quizzes/${encodeURIComponent(quiz.id)}/attempts?pageNum=1&pageSize=50`)
    attemptsByQuiz.value[quiz.id] = pageData(page)
  } catch (error) { notifyError(error) }
}

function openGrading(quiz, attempt) {
  uni.navigateTo({ url: `/pages/quiz-attempt/index?quizId=${encodeURIComponent(quiz.id)}&attemptId=${encodeURIComponent(attempt.id)}&grade=1` })
}

async function start(quiz) {
  try {
    const started = await api.post(`/quizzes/${encodeURIComponent(quiz.id)}/attempts`)
    uni.navigateTo({ url: `/pages/quiz-attempt/index?attemptId=${encodeURIComponent(started.attempt.id)}&quizId=${encodeURIComponent(quiz.id)}` })
  } catch (error) { notifyError(error) }
}

function openResults(quiz) {
  uni.navigateTo({ url: `/pages/quiz-attempt/index?quizId=${encodeURIComponent(quiz.id)}&results=1` })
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
  <view class="app-shell quiz-page">
    <view class="eyebrow">PRACTICE & REFLECTION</view>
    <text class="display-title">让理解，更进一步。</text>
    <text class="subtitle">每一次练习，都是一次清晰的回望。</text>
    <template v-if="!courseId">
      <text class="section-title">选择一门课程</text>
      <view v-for="course in availableCourses" :key="course.id" class="surface course-choice" @tap="selectCourse(course)">
        <view><text class="bank-title">{{ course.name }}</text><text class="muted">{{ course.semester }}</text></view><text class="arrow">↗</text>
      </view>
      <view v-if="!availableCourses.length" class="surface empty">还没有可用课程。</view>
    </template>
    <template v-else>
    <view v-if="isManager" class="bank-link surface" @tap="uni.navigateTo({ url: `/pages/question-bank/index?courseId=${courseId}` })">
      <view><text class="bank-title">题库与试卷</text><text class="muted">管理题目，组织练习</text></view><text class="arrow">↗</text>
    </view>
    <view class="quiz-list">
      <view v-for="quiz in quizzes" :key="quiz.id" class="surface quiz-card">
        <view class="row-between"><text class="quiz-status">{{ label(quiz.status) }}</text><text class="quiz-duration">{{ quiz.durationMinutes ? `${quiz.durationMinutes} 分钟` : '不限时' }}</text></view>
        <text class="quiz-title">{{ quiz.title }}</text>
        <text class="quiz-time">{{ quiz.startsAt || '开放时间未设置' }}</text>
        <view class="quiz-actions">
          <button v-if="isManager && quiz.status === 'DRAFT'" class="primary-button" @tap="publish(quiz)">发布测验</button>
          <button v-else-if="!isManager && (quiz.status === 'PUBLISHED' || quiz.status === 'IN_PROGRESS')" class="primary-button" @tap="start(quiz)">进入测验</button>
          <button v-if="isManager && quiz.status === 'IN_PROGRESS'" class="secondary-button" @tap="endQuiz(quiz)">结束测验</button>
          <button v-if="isManager && quiz.status === 'ENDED'" class="secondary-button" @tap="toggleAttempts(quiz)">{{ attemptsByQuiz[quiz.id] ? '收起作答' : '查看作答' }}</button>
          <button v-if="isManager && quiz.status === 'ENDED' && !quiz.resultsPublished" class="secondary-button" @tap="publishResults(quiz)">公布成绩</button>
          <button v-if="!isManager && quiz.status === 'ENDED' && quiz.resultsPublished" class="secondary-button" @tap="openResults(quiz)">查看成绩</button>
        </view>
        <view v-if="attemptsByQuiz[quiz.id]" class="attempt-list">
          <view v-for="attempt in attemptsByQuiz[quiz.id]" :key="attempt.id" class="attempt-row">
            <view><text class="attempt-name">{{ attempt.userId || '学生' }}</text><text class="attempt-meta">第 {{ attempt.attemptNo }} 次 · {{ attempt.status }}</text></view>
            <text v-if="['SUBMITTED', 'PENDING_GRADING', 'GRADED'].includes(attempt.status)" class="grade-action" @tap="openGrading(quiz, attempt)">查看 / 批改</text>
          </view>
          <text v-if="!attemptsByQuiz[quiz.id].length" class="muted">目前没有作答记录。</text>
        </view>
      </view>
    </view>
    <view v-if="!quizzes.length" class="empty surface">还没有测验安排。</view>
    <button v-if="!isManager" class="secondary-button wrong-toggle" @tap="toggleWrongQuestions">{{ showWrongQuestions ? '收起错题' : '错题回顾' }}</button>
    <view v-if="showWrongQuestions" class="wrong-list">
      <view v-for="(question, index) in wrongQuestions" :key="question.questionId" class="surface wrong-card">
        <text class="question-index">WRONG QUESTION 0{{ index + 1 }}</text>
        <text class="wrong-stem">{{ question.stem }}</text>
        <text v-if="question.answer?.length" class="wrong-answer">你的答案：{{ question.answer.join('、') }}</text>
        <text v-if="question.analysis" class="wrong-answer">解析：{{ question.analysis }}</text>
      </view>
      <view v-if="!wrongQuestions.length" class="surface empty">还没有错题，继续保持。</view>
    </view>

    <button v-if="isManager" class="primary-button create-toggle" @tap="beginCreate">{{ creating ? '收起' : '＋ 创建测验' }}</button>
    <view v-if="creating" class="surface create-card">
      <text class="form-title">新建测验草稿</text>
      <input v-model="title" class="form-input" placeholder="测验名称" maxlength="200" />
      <picker :range="papers" range-key="name" @change="paperIndex = Number($event.detail.value)">
        <view class="form-input picker-value">{{ paperIndex >= 0 ? papers[paperIndex]?.name : '选择一份试卷' }}</view>
      </picker>
      <input v-model="duration" class="form-input" type="number" placeholder="作答时长（分钟，可留空）" />
      <button class="primary-button" @tap="createQuiz">保存草稿</button>
      <text v-if="!papers.length" class="muted">没有可用试卷，请先在题库中创建试卷。</text>
    </view>
    </template>
  </view>
</template>

<style lang="scss" scoped>
.quiz-page { padding-top: 42rpx; }
.subtitle { display: block; margin-top: -12rpx; color: var(--muted); font-size: 21rpx; }
.section-title { display: block; margin: 22rpx 0 12rpx; color: var(--forest); font: 500 26rpx Georgia, serif; }
.course-choice { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12rpx; padding: 18rpx; }
.bank-title { display: block; color: #39443b; font-size: 21rpx; font-weight: 600; }
.course-choice .muted { display: block; margin-top: 6rpx; color: #96988f; font-size: 17rpx; }
.bank-link { display: flex; align-items: center; justify-content: space-between; margin: 22rpx 0; padding: 18rpx 20rpx; }
.bank-title { display: block; color: var(--forest); font-size: 22rpx; font-weight: 600; }
.bank-link .muted { display: block; margin-top: 7rpx; color: #96988f; font-size: 18rpx; }
.arrow { color: var(--clay); font-size: 30rpx; }
.quiz-list { display: flex; flex-direction: column; gap: 14rpx; margin-top: 24rpx; }
.quiz-card { padding: 22rpx; }
.quiz-status { color: var(--clay); font-size: 18rpx; }
.quiz-duration, .quiz-time { color: #96988f; font-size: 18rpx; }
.quiz-title { display: block; margin: 16rpx 0 11rpx; color: #354139; font: 500 30rpx Georgia, serif; }
.quiz-actions { display: flex; gap: 10rpx; margin-top: 18rpx; }
.quiz-actions button { min-height: 66rpx; flex: 1; font-size: 20rpx; }
.attempt-list { margin-top: 16rpx; padding-top: 12rpx; border-top: 1rpx solid #efeee8; }
.attempt-row { display: flex; align-items: center; justify-content: space-between; padding: 10rpx 0; }
.attempt-name, .attempt-meta { display: block; }
.attempt-name { color: #485148; font-size: 18rpx; }
.attempt-meta { margin-top: 4rpx; color: #999b93; font-size: 15rpx; }
.grade-action { color: var(--clay); font-size: 17rpx; }
.wrong-toggle { margin-top: 18rpx; }
.wrong-list { margin-top: 14rpx; }
.wrong-card { margin-bottom: 12rpx; padding: 18rpx; }
.question-index { color: var(--clay); font-size: 16rpx; letter-spacing: 1rpx; }
.wrong-stem { display: block; margin: 10rpx 0; color: #3e493f; font-size: 20rpx; line-height: 1.5; }
.wrong-answer { display: block; margin-top: 7rpx; color: #858981; font-size: 17rpx; line-height: 1.45; }
.empty { margin-top: 18rpx; padding: 40rpx; color: #92958d; text-align: center; }
.create-toggle { margin-top: 22rpx; }
.create-card { margin-top: 14rpx; padding: 20rpx; }
.form-title { display: block; margin-bottom: 12rpx; color: var(--forest); font-size: 23rpx; font-weight: 600; }
.picker-value { display: flex; align-items: center; color: #777b74; }
.create-card .primary-button { margin-bottom: 14rpx; }
.create-card .muted { color: #92958d; font-size: 17rpx; }
</style>
