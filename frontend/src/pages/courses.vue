<script setup>
import { onShow } from '@dcloudio/uni-app'
import { computed, reactive, ref } from 'vue'
import SelectField from '../components/SelectField.vue'
import { api } from '../services/api'
import { hasPermission, isAdmin as isAdminUser, notifyError, pageData, queryString, requireSession, userRoles } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'
import { usePageTransition } from '../services/page-transition'
import { navigate } from '../services/router'

const courses = ref([])
const majors = ref([])
const classes = ref([])
const assessmentMethods = ref([])
const courseCategories = ref([])
const semesterOptions = ref([])
const classLoading = ref(false)
let classRequestId = 0
const pageEntering = usePageTransition()
const applicationPage = usePagedList(10)
const applications = applicationPage.items
const applicationHasMore = applicationPage.hasMore
const applicationLoading = applicationPage.loading
const applicationTotal = applicationPage.total
const loading = ref(false)
const keyword = ref('')
const joinCode = ref('')
const courseCode = ref('')
const searchedCourseCode = ref('')
const showCreate = ref(false)
const canCreate = computed(() => userRoles().includes('teacher')
  && !userRoles().includes('admin')
  && hasPermission('course.create'))
const isAdmin = computed(isAdminUser)
const isTeacher = computed(() => userRoles().includes('teacher') && !isAdmin.value)
const canJoinCourse = computed(() => userRoles().includes('student')
  && hasPermission('course.join'))
const courseForm = reactive({
  name: '', semester: currentSemester(), assessmentMethod: '', courseNo: '', majorCode: '',
  departmentId: '', classId: '', categoryId: ''
})
const majorOptions = computed(() => majors.value.map(item => ({
  ...item,
  displayLabel: `${item.courseNo} · 考研代码 ${item.code} · ${item.name}`
})))
const selectedMajor = computed(() => majors.value.find(item =>
  item.code === courseForm.majorCode && item.courseNo === courseForm.courseNo
))
const classOptions = computed(() => classes.value.map(item => ({
  ...item,
  displayLabel: `${item.classNumber}班`
})))
const selectedClass = computed(() => classes.value.find(item => item.id === courseForm.classId))
const pageNum = ref(1)
const total = ref(0)

onShow(() => {
  if (!requireSession()) return
  loadCourses(true)
  if (hasPermission('course.applications.mine')) loadApplications(true)
  if (canCreate.value) loadCourseCatalogs()
})

function currentSemester(now = new Date()) {
  const season = now.getMonth() < 7 ? '春季' : '秋季'
  return `${now.getFullYear()} ${season}`
}

async function loadCourseCatalogs() {
  try {
    const [majorItems, assessmentItems, categoryItems, semesterItems] = await Promise.all([
      api.get('/catalog/MAJOR'),
      api.get('/catalog/ASSESSMENT_METHOD'),
      api.get('/catalog/CATEGORY'),
      api.get('/catalog/SEMESTER')
    ])
    majors.value = Array.isArray(majorItems)
      ? majorItems.filter(item => item.status === 1 && item.departmentId)
      : []
    assessmentMethods.value = Array.isArray(assessmentItems)
      ? assessmentItems.filter(item => item.status === 1)
      : []
    courseCategories.value = Array.isArray(categoryItems)
      ? categoryItems.filter(item => item.status === 1)
      : []
    semesterOptions.value = Array.isArray(semesterItems)
      ? semesterItems.filter(item => item.status === 1)
      : []
  } catch (error) { notifyError(error) }
}

async function loadCourses(reset = true) {
  if (!requireSession() || loading.value) return
  loading.value = true
  try {
    const nextPage = reset ? 1 : pageNum.value + 1
    const query = queryString({
      pageNum: String(nextPage),
      pageSize: '20',
      keyword: keyword.value.trim(),
      courseCode: isTeacher.value ? searchedCourseCode.value : ''
    })
    const result = await api.get(`/courses?${query}`)
    courses.value = reset ? pageData(result) : courses.value.concat(pageData(result))
    pageNum.value = nextPage
    total.value = result.total || 0
  } catch (error) {
    notifyError(error)
  } finally {
    loading.value = false
  }
}

async function loadApplications(reset = false) {
  if (!requireSession() || !hasPermission('course.applications.mine')) return
  try {
    await applicationPage.load((pageNum, pageSize) => api.get(pagedUrl('/course-join-applications/mine', pageNum, pageSize)), reset)
  } catch (error) { notifyError(error) }
}

async function withdrawApplication(application) {
  try {
    await api.delete(`/course-join-applications/${encodeURIComponent(application.id)}`)
    applications.value = applications.value.filter(item => item.id !== application.id)
    applicationTotal.value = Math.max(0, applicationTotal.value - 1)
    uni.showToast({ title: '已撤回加入申请', icon: 'success' })
  } catch (error) { notifyError(error) }
}

function leaveCourse(course) {
  uni.showModal({
    title: '退出课程',
    content: `退出“${course.name}”后将无法继续访问课程内容和参与活动，确定退出吗？`,
    confirmText: '确认退出',
    success: async ({ confirm }) => {
      if (!confirm) return
      try {
        await api.delete(`/courses/${encodeURIComponent(course.id)}/members/me`)
        courses.value = courses.value.filter(item => item.id !== course.id)
        total.value = Math.max(0, total.value - 1)
        uni.showToast({ title: '已退出课程', icon: 'success' })
      } catch (error) { notifyError(error) }
    }
  })
}

async function searchByName() {
  courseCode.value = ''
  searchedCourseCode.value = ''
  await loadCourses(true)
}

async function searchByCourseCode() {
  const code = courseCode.value.trim()
  if (!code) {
    searchedCourseCode.value = ''
    return loadCourses(true)
  }
  if (!/^[2-9A-HJ-NP-Z]{8}$/i.test(code)) {
    return uni.showToast({ title: '请输入有效的 8 位教学班码', icon: 'none' })
  }
  keyword.value = ''
  searchedCourseCode.value = code
  await loadCourses(true)
}

async function clearCourseCode() {
  courseCode.value = ''
  searchedCourseCode.value = ''
  await loadCourses(true)
}

function openCourse(course) {
  navigate('courseDetail', {
    courseId: course.id,
    courseCode: isTeacher.value ? searchedCourseCode.value : ''
  })
}

async function applyWithCode() {
  const code = joinCode.value.trim()
  if (!/^[2-9A-HJ-NP-Z]{8}$/i.test(code)) {
    return uni.showToast({ title: '请输入有效的 8 位班级加入码', icon: 'none' })
  }
  try {
    await api.post('/course-join-applications', { joinCode: code })
    joinCode.value = ''
    uni.showToast({ title: '加入申请已提交', icon: 'success' })
    await Promise.all([loadCourses(true), loadApplications(true)])
  } catch (error) {
    notifyError(error)
  }
}

async function selectMajor(majorId) {
  const requestId = ++classRequestId
  const major = majors.value.find(item => item.id === majorId)
  courseForm.classId = ''
  classes.value = []
  if (!major) {
    classLoading.value = false
    courseForm.courseNo = ''
    courseForm.majorCode = ''
    courseForm.departmentId = ''
    return
  }
  courseForm.courseNo = major.courseNo
  courseForm.majorCode = major.code
  courseForm.departmentId = major.departmentId
  classLoading.value = true
  try {
    const result = await api.get(`/catalog/CLASS?majorId=${encodeURIComponent(major.id)}`)
    if (requestId === classRequestId) {
      classes.value = Array.isArray(result) ? result.filter(item => item.status === 1) : []
    }
  } catch (error) {
    if (requestId === classRequestId) notifyError(error)
  } finally {
    if (requestId === classRequestId) classLoading.value = false
  }
}

async function createCourse() {
  if (!courseForm.name.trim() || !courseForm.semester.trim()) {
    return uni.showToast({ title: '课程名称和学期不能为空', icon: 'none' })
  }
  if (!selectedMajor.value) {
    return uni.showToast({ title: '请先选择专业', icon: 'none' })
  }
  if (!selectedClass.value) {
    return uni.showToast({ title: '请选择该专业下的教学班', icon: 'none' })
  }
  if (!courseForm.categoryId) {
    return uni.showToast({ title: '请选择课程分类', icon: 'none' })
  }
  try {
    const result = await api.post('/courses', {
      name: courseForm.name.trim(),
      courseNo: courseForm.courseNo,
      majorCode: courseForm.majorCode,
      departmentId: courseForm.departmentId,
      classId: courseForm.classId,
      categoryId: courseForm.categoryId,
      semester: courseForm.semester.trim(),
      assessmentMethod: courseForm.assessmentMethod.trim()
    })
    showCreate.value = false
    Object.assign(courseForm, {
      name: '', semester: currentSemester(), assessmentMethod: '', courseNo: '', majorCode: '',
      departmentId: '', classId: '', categoryId: ''
    })
    classes.value = []
    courseCode.value = ''
    searchedCourseCode.value = ''
    await loadCourses(true)
    navigate('courseDetail', { courseId: result.id })
  } catch (error) {
    notifyError(error)
  }
}

function statusLabel(status) {
  return ({ PUBLISHED: '进行中', DRAFT: '草稿', PENDING_REVIEW: '审核中', REJECTED: '需修改', ARCHIVED: '已归档' })[status] || status || '课程'
}
</script>

<template>
  <WebPageShell>
  <view :class="['app-shell', 'courses-page', { 'page-entering': pageEntering }]">
    <view class="eyebrow">{{ isTeacher ? 'MY TEACHING COURSES' : isAdmin ? 'COURSE MANAGEMENT' : 'YOUR CURRICULUM' }}</view>
    <text class="display-title">课程，正在展开。</text>
    <text class="subtitle">{{ isTeacher ? '这里只显示你创建或负责授课的课程。' : '在这里，找到下一段值得投入的时间。' }}</text>

    <view class="search surface">
      <text class="search-icon">⌕</text>
      <input v-model="keyword" data-testid="course-name-search" placeholder="搜索课程名称" confirm-type="search" @confirm="searchByName" />
      <text data-testid="course-name-search-submit" class="search-action" @tap="searchByName">搜索</text>
    </view>
    <view v-if="isTeacher" class="search surface course-code-search">
      <input v-model="courseCode" data-testid="course-code-search" placeholder="输入教师分享的 8 位教学班码" maxlength="8" confirm-type="search" @confirm="searchByCourseCode" />
      <text data-testid="course-code-search-submit" class="search-action" @tap="searchByCourseCode">按码查找</text>
      <text v-if="searchedCourseCode" class="search-action" @tap="clearCourseCode">清除</text>
    </view>
    <view v-if="canJoinCourse" class="join-row">
      <view class="join-copy"><text class="join-title">加入课程教学班</text><text class="muted">输入授课教师分享的 8 位加入码</text></view>
      <input v-model="joinCode" data-testid="course-join-code" class="join-input" placeholder="8 位加入码" maxlength="8" />
      <button data-testid="course-join-submit" class="join-button" @tap="applyWithCode">申请加入</button>
    </view>
    <text v-if="canJoinCourse" class="join-note">加入码只对应一个教师创建的课程教学班；提交后需由授课教师审核。</text>

    <view class="row-between course-heading"><text>{{ isTeacher ? searchedCourseCode ? '课程码搜索结果' : '我创建和授课的课程' : isAdmin ? '课程管理' : '我的课程' }}</text><text>{{ total }} 门</text></view>
    <view v-if="courses.length" class="course-list">
      <view v-for="course in courses" :key="course.id" data-testid="course-card" class="course-card surface" @tap="openCourse(course)">
        <view class="course-card-head"><text class="course-mark">{{ course.courseNo ? `专业号 ${course.courseNo} · ${course.classNumber ? `${course.classNumber}班` : '历史课程'}` : '课程教学班' }}</text><text class="status">{{ statusLabel(course.status) }}</text></view>
        <text class="semester">{{ course.semester || '课程空间' }}</text>
        <text class="course-name">{{ course.name }}</text>
        <text v-if="course.status === 'REJECTED' && course.reviewReason" class="review-reason">审核意见：{{ course.reviewReason }}</text>
        <view class="bottom-line"><text>{{ course.assessmentMethod || '持续学习' }}</text><text class="arrow">↗</text></view>
        <button v-if="canJoinCourse" data-testid="course-leave" class="secondary-button leave-course" @tap.stop="leaveCourse(course)">退出课程</button>
      </view>
    </view>
    <view v-else class="empty surface">
      <text class="empty-mark">∅</text><text class="empty-title">还没有可显示的课程</text>
      <text class="muted">{{ isTeacher ? '你创建或负责授课的课程会显示在这里。' : '课程发布后，会出现在这个空间里。' }}</text>
    </view>
    <view v-if="hasPermission('course.applications.mine') && applications.length" class="applications">
      <view class="row-between course-heading"><text>加入申请</text><text>{{ applicationTotal }} 条</text></view>
      <view v-for="application in applications" :key="application.id" class="surface application-row">
        <view>
          <text class="application-title">{{ application.courseName || application.courseId }}</text>
          <text class="muted">{{ application.classNumber ? `${application.classNumber}班 · ` : '' }}{{ application.createdAt }}</text>
        </view>
        <view class="application-actions">
          <text :class="['application-status', { approved: application.status === 'APPROVED' }]">{{ application.status === 'PENDING' ? '待审核' : application.status === 'APPROVED' ? '已通过' : application.status === 'REJECTED' ? '未通过' : application.status === 'WITHDRAWN' ? '已撤回' : application.status }}</text>
          <button v-if="application.status === 'PENDING'" class="secondary-button" @tap.stop="withdrawApplication(application)">撤回</button>
        </view>
      </view>
      <view class="pagination-control">
        <button v-if="applicationHasMore" class="secondary-button" :loading="applicationLoading" @tap="loadApplications()">加载更多申请</button>
        <text v-else>已显示 {{ applications.length }} / {{ applicationTotal }} 条</text>
      </view>
    </view>

    <button v-if="canCreate" data-testid="course-create-toggle" class="primary-button create-toggle" @tap="showCreate = !showCreate">
      {{ showCreate ? '收起课程表单' : '＋ 创建课程' }}
    </button>
    <view v-if="showCreate" class="create-card surface">
      <text class="card-title">创建课程草稿</text>
      <input v-model="courseForm.name" data-testid="course-name" class="form-input" placeholder="课程名称" maxlength="200" />
      <SelectField
        test-id="course-major"
        v-if="majorOptions.length"
        :model-value="selectedMajor?.id || ''"
        :options="majorOptions"
        label-key="displayLabel"
        placeholder="选择所属专业"
        @change="selectMajor"
      />
      <text v-else class="major-empty">专业目录尚无启用项，请联系管理员补充。</text>
      <SelectField
        test-id="course-class"
        :model-value="courseForm.classId"
        :options="classOptions"
        label-key="displayLabel"
        :disabled="!selectedMajor || classLoading || !classOptions.length"
        :placeholder="!selectedMajor ? '请先选择专业' : classLoading ? '正在加载教学班…' : classOptions.length ? '选择教学班' : '该专业暂无启用教学班'"
        @change="courseForm.classId = $event"
      />
      <text class="major-note">专业和班级由管理员维护；创建后系统会自动生成该课程教学班的唯一加入码。</text>
      <view v-if="semesterOptions.length" class="semester-options">
        <text v-for="item in semesterOptions" :key="item.id" :class="['semester-chip', { selected: courseForm.semester === item.name }]" @tap="courseForm.semester = item.name">{{ item.name }}</text>
      </view>
      <input v-model="courseForm.semester" data-testid="course-semester" class="form-input" placeholder="学期，例如 2026 秋季" maxlength="100" />
      <SelectField
        test-id="course-category"
        :model-value="courseForm.categoryId"
        :options="courseCategories"
        placeholder="选择课程分类"
        @change="courseForm.categoryId = $event"
      />
      <SelectField
        test-id="course-assessment"
        :model-value="courseForm.assessmentMethod"
        :options="assessmentMethods"
        value-key="name"
        placeholder="选择考核方式（选填）"
        @change="courseForm.assessmentMethod = $event"
      />
      <button data-testid="course-save-draft" class="primary-button" @tap="createCourse">保存草稿</button>
    </view>
    <text v-if="loading" class="loading">正在整理课程…</text>
    <text v-else-if="courses.length < total" class="load-more" @tap="loadCourses(false)">继续加载</text>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.courses-page { padding-top: 45rpx; }
.subtitle { display: block; max-width: 540rpx; margin-top: -14rpx; color: var(--muted); font-size: 21rpx; line-height: 1.6; }
.search { display: flex; height: 90rpx; align-items: center; margin: 29rpx 0 14rpx; padding: 0 22rpx; border-radius: 20rpx 20rpx 20rpx 6rpx; }
.courses-page .search.surface { border-color: rgba(74, 104, 132, .18); background: #e2eaf2; box-shadow: none; }
.courses-page .search.surface:focus-within { border-color: var(--brand); box-shadow: 0 0 0 3rpx rgba(93, 120, 148, .12); }
.search-icon { margin-right: 14rpx; color: var(--secondary); font-size: 38rpx; }
.search input { min-width: 0; flex: 1; background: transparent; color: var(--ink); font-size: 22rpx; }
.search-action { padding-left: 18rpx; color: var(--brand); font-size: 20rpx; font-weight: 650; }
.join-row { display: flex; align-items: center; gap: 11rpx; padding: 18rpx; border: 1rpx solid rgba(74, 84, 93, .12); border-radius: 18rpx 18rpx 18rpx 6rpx; background: #dfe4e8; }
.join-copy { display: flex; flex: 1; flex-direction: column; min-width: 135rpx; }
.join-title { color: var(--ink); font: 600 21rpx Georgia, serif; }
.join-copy .muted { margin-top: 7rpx; color: var(--muted); font-size: 15rpx; }
.join-input { width: 155rpx; height: 62rpx; padding: 0 11rpx; border: 1rpx solid rgba(74, 84, 93, .17); border-radius: 10rpx; background: #f7f9fa; color: var(--ink); font-size: 19rpx; }
.join-input::placeholder { color: #93979a; }
.join-note { display: block; margin: 8rpx 8rpx 0; color: #888c90; font-size: 15rpx; line-height: 1.5; }
.join-button { height: 62rpx; margin: 0; padding: 0 15rpx; border-radius: 10rpx 10rpx 10rpx 3rpx; background: #68727b; color: #f7f9fa; font-size: 18rpx; font-weight: 600; line-height: 62rpx; }
.course-heading { margin: 31rpx 0 15rpx; color: var(--muted); font-size: 18rpx; }
.course-list { display: flex; flex-direction: column; gap: 13rpx; }
.course-card { position: relative; overflow: hidden; padding: 22rpx; border-radius: 19rpx 19rpx 19rpx 6rpx; }
.course-card:nth-child(3n + 2) { background: #e9edf0; }
.course-card:nth-child(3n + 3) { background: #ebeff2; }
.course-card::after { position: absolute; top: -48rpx; right: -34rpx; width: 145rpx; height: 145rpx; border: 1rpx solid rgba(104, 114, 123, .13); border-radius: 50%; content: ""; }
.course-card:nth-child(3n + 2)::after { border-color: rgba(96, 124, 150, .13); }
.course-card:nth-child(3n + 3)::after { border-color: rgba(108, 135, 160, .16); }
.course-card-head { position: relative; z-index: 1; display: flex; align-items: center; justify-content: space-between; margin-bottom: 21rpx; }
.course-mark { color: #8a8e91; font: 14rpx Georgia, serif; letter-spacing: 1.5rpx; }
.semester { color: var(--muted); font-size: 17rpx; }
.status { padding: 7rpx 12rpx; border-radius: 20rpx; background: #e0e5e9; color: #5a6570; font-size: 15rpx; }
.course-name { position: relative; z-index: 1; display: block; max-width: 85%; margin: 8rpx 0 21rpx; color: var(--ink); font: 500 31rpx/1.35 Georgia, serif; }
.review-reason { display: block; margin: -10rpx 0 16rpx; color: #59728a; font-size: 19rpx; line-height: 1.5; }
.bottom-line { position: relative; z-index: 1; display: flex; align-items: center; justify-content: space-between; padding-top: 14rpx; border-top: 1rpx solid rgba(48, 54, 59, .08); color: var(--muted); font-size: 17rpx; }
.leave-course { position: relative; z-index: 1; margin: 13rpx 0 0 auto; }
.arrow { color: var(--secondary); font-size: 27rpx; }
.empty { display: flex; flex-direction: column; align-items: center; padding: 52rpx 20rpx; border-radius: 28rpx 28rpx 28rpx 8rpx; text-align: center; }
.empty-mark { color: var(--secondary); font: 58rpx Georgia, serif; }
.empty-title { margin: 14rpx 0 8rpx; color: var(--ink); font-size: 23rpx; }
.empty .muted { font-size: 19rpx; }
.create-toggle { margin-top: 24rpx; }
.create-card { margin-top: 16rpx; padding: 22rpx; }
.card-title { display: block; margin-bottom: 12rpx; color: var(--brand); font-size: 24rpx; font-weight: 600; }
.major-note, .major-empty { display: block; margin: 4rpx 4rpx 12rpx; color: #81868a; font-size: 16rpx; line-height: 1.45; }
.semester-options { display: flex; flex-wrap: wrap; gap: 8rpx; margin: 8rpx 0 10rpx; }
.semester-chip { padding: 8rpx 14rpx; border: 1rpx solid #d8dde2; border-radius: 24rpx; color: #818589; font-size: 16rpx; }
.semester-chip.selected { border-color: #98a2ab; background: #e9edf1; color: #525e69; }
.loading, .load-more { display: block; padding: 26rpx; color: #8d9195; font-size: 19rpx; text-align: center; }
.application-row { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10rpx; padding: 16rpx; border-radius: 18rpx 18rpx 18rpx 5rpx; }
.application-title { display: block; max-width: 470rpx; overflow: hidden; color: #3d4247; font-size: 19rpx; text-overflow: ellipsis; white-space: nowrap; }
.application-row .muted { display: block; margin-top: 5rpx; color: #93979b; font-size: 15rpx; }
.application-status { color: var(--secondary); font-size: 17rpx; }
.application-status.approved { color: #5a6570; }
.application-actions { display: flex; align-items: center; gap: 10rpx; }
.application-actions button { min-height: 54rpx; padding: 0 16rpx; font-size: 16rpx; }
@media screen and (min-width: 768px) { .courses-page { max-width: 760px; } .course-list { display: grid; grid-template-columns: repeat(2, 1fr); } }
</style>
