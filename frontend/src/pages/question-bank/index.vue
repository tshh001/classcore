<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { computed, reactive, ref } from 'vue'
import { api } from '../../services/api'
import { notifyError, requireSession } from '../../services/format'
import { pagedUrl, usePagedList } from '../../services/pagination'

const courseId = ref('')
const questionPage = usePagedList()
const paperPage = usePagedList()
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
const paperName = ref('')
const selectedQuestions = ref([])
const scores = ref({})
const form = reactive({ type: 'SINGLE', stem: '', optionsText: '', answerText: 'A', analysis: '' })
const canManage = computed(() => {
  const user = uni.getStorageSync('currentUser') || {}
  return (user.roles || []).some(role => ['admin', 'teacher'].includes(role))
})

onLoad(options => { courseId.value = options.courseId || '' })
onShow(load)

async function load(reset = true) {
  if (!requireSession()) return
  try {
    await questionPage.load((pageNum, pageSize) => api.get(pagedUrl('/questions', pageNum, pageSize, {
      courseId: courseId.value
    })), reset)
  } catch (error) { notifyError(error) }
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
    const type = form.type
    const options = ['SINGLE', 'MULTIPLE'].includes(type) ? optionList() : []
    const answer = type === 'TRUE_FALSE'
      ? [form.answerText.toLowerCase()]
      : ['SINGLE', 'MULTIPLE'].includes(type)
        ? form.answerText.split(',').map(value => value.trim()).filter(Boolean)
        : []
    await api.post('/questions', {
      courseId: courseId.value || null,
      type,
      stem: form.stem.trim(),
      options,
      answer,
      analysis: form.analysis.trim() || null,
      knowledgePointIds: []
    })
    Object.assign(form, { type: 'SINGLE', stem: '', optionsText: '', answerText: 'A', analysis: '' })
    creating.value = false
    await load()
    uni.showToast({ title: '题目已加入题库', icon: 'success' })
  } catch (error) { notifyError(error) }
  finally { saving.value = false }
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
    await api.post('/papers', {
      name: paperName.value.trim(),
      questions: selectedQuestions.value.map(questionId => ({
        questionId,
        score: Number(scores.value[questionId]) || 1
      }))
    })
    paperName.value = ''
    selectedQuestions.value = []
    scores.value = {}
    uni.showToast({ title: '试卷草稿已创建', icon: 'success' })
    activeTab.value = 'papers'
  } catch (error) { notifyError(error) }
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
  <view class="app-shell bank-page">
    <view class="eyebrow">KNOWLEDGE LIBRARY</view>
    <text class="display-title">题目与试卷。</text>
    <view class="tabs">
      <text :class="{ active: activeTab === 'questions' }" @tap="switchTab('questions')">题库</text>
      <text :class="{ active: activeTab === 'papers' }" @tap="switchTab('papers')">试卷</text>
    </view>

    <template v-if="activeTab === 'questions'">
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
      </view>
      <view v-if="!questions.length" class="surface empty">还没有题目记录。</view>
      <view class="pagination-control">
        <button v-if="questionHasMore" class="secondary-button" :loading="questionLoading" @tap="load(false)">加载更多题目</button>
        <text v-else>已显示 {{ questions.length }} / {{ questionTotal }} 道题目</text>
      </view>
      <button v-if="canManage" class="primary-button action-button" @tap="creating = !creating">＋ 新建题目</button>
      <view v-if="creating" class="surface create-card">
        <text class="form-title">编写一道题目</text>
        <picker :range="['SINGLE', 'MULTIPLE', 'TRUE_FALSE', 'SUBJECTIVE']" @change="form.type = ['SINGLE', 'MULTIPLE', 'TRUE_FALSE', 'SUBJECTIVE'][Number($event.detail.value)]">
          <view class="form-input picker-value">题型：{{ questionType(form.type) }}</view>
        </picker>
        <textarea v-model="form.stem" class="text-area" placeholder="题干内容" maxlength="10000" />
        <textarea v-if="['SINGLE', 'MULTIPLE'].includes(form.type)" v-model="form.optionsText" class="text-area" placeholder="每行一个选项，例如：&#10;地球&#10;月球" />
        <input v-if="['SINGLE', 'MULTIPLE'].includes(form.type)" v-model="form.answerText" class="form-input" placeholder="标准答案编号，如 A 或 A,C" />
        <picker v-if="form.type === 'TRUE_FALSE'" :range="['true', 'false']" @change="form.answerText = ['true', 'false'][Number($event.detail.value)]">
          <view class="form-input picker-value">判断答案：{{ form.answerText }}</view>
        </picker>
        <textarea v-model="form.analysis" class="text-area compact" placeholder="解析（可选）" />
        <button class="primary-button" :loading="saving" @tap="createQuestion">保存题目</button>
      </view>
      <view v-if="canManage && selectedQuestions.length" class="surface paper-builder">
        <text class="form-title">将已选题目组成试卷（{{ selectedQuestions.length }}）</text>
        <input v-model="paperName" class="form-input" placeholder="试卷名称" maxlength="200" />
        <button class="secondary-button" @tap="createPaper">创建试卷草稿</button>
      </view>
    </template>
    <template v-else>
      <view v-for="paper in papers" :key="paper.id" class="surface paper-card">
        <text class="paper-name">{{ paper.name }}</text><text class="muted">{{ paper.questions?.length || 0 }} 道题 · {{ paper.totalScore }} 分</text>
      </view>
      <view v-if="!papers.length" class="surface empty">还没有试卷。先从题库中选择题目创建试卷。</view>
      <view class="pagination-control">
        <button v-if="paperHasMore" class="secondary-button" :loading="paperLoading" @tap="loadMorePapers">加载更多试卷</button>
        <text v-else>已显示 {{ papers.length }} / {{ paperTotal }} 份试卷</text>
      </view>
    </template>
    <text v-if="questionLoading" class="loading">正在载入…</text>
  </view>
</template>

<style lang="scss" scoped>
.bank-page { padding-top: 42rpx; }
.tabs { display: flex; gap: 30rpx; margin: 20rpx 0; border-bottom: 1rpx solid #e8e5dc; }
.tabs text { padding: 12rpx 2rpx; color: #999b93; font-size: 21rpx; }
.tabs .active { border-bottom: 4rpx solid var(--clay); color: var(--forest); font-weight: 600; }
.question-row, .paper-card { margin-bottom: 12rpx; padding: 18rpx; }
.question-row { border: 1rpx solid transparent; transition: border-color .16s ease, background-color .16s ease; }
.question-row.selected { border-color: rgba(67,94,75,.38); background: #f3f5ef; }
.type-tag { color: var(--clay); font-size: 17rpx; }
.stem { display: block; margin: 12rpx 0; color: #354139; font-size: 22rpx; line-height: 1.5; }
.muted { color: #95988f; font-size: 17rpx; }
.selection-checkbox { display: flex; width: 34rpx; height: 34rpx; align-items: center; justify-content: center; border: 2rpx solid #c8d0c6; border-radius: 8rpx; background: #fff; }
.selection-checkbox.checked { border-color: #496751; background: #496751; box-shadow: 0 0 0 5rpx rgba(73,103,81,.1); }
.selection-checkbox text { color: #fff; font-size: 21rpx; font-weight: 700; line-height: 1; }
.empty { padding: 36rpx; color: #8f938a; text-align: center; }
.action-button { margin: 18rpx 0; }
.create-card, .paper-builder { margin: 14rpx 0; padding: 20rpx; }
.form-title { display: block; margin-bottom: 13rpx; color: var(--forest); font-size: 23rpx; font-weight: 600; }
.picker-value { display: flex; align-items: center; color: #777b74; }
.text-area { width: auto; min-height: 150rpx; margin: 12rpx 0; padding: 15rpx; border: 1rpx solid #e6e5dd; border-radius: 12rpx; background: #fcfbf7; font-size: 20rpx; }
.text-area.compact { min-height: 95rpx; }
.create-card .primary-button, .paper-builder .secondary-button { margin-top: 10rpx; }
.paper-name { display: block; margin-bottom: 8rpx; color: #3b453d; font: 500 25rpx Georgia, serif; }
.loading { display: block; padding: 22rpx; color: #96988f; text-align: center; }
</style>
