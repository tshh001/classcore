<script setup>
import { onLoad } from '@dcloudio/uni-app'
import { computed, reactive, ref } from 'vue'
import SelectField from '../components/SelectField.vue'
import { api } from '../services/api'
import { notifyError, requireSession } from '../services/format'
import { relaunch } from '../services/router'

const courseId = ref('')
const course = ref(null)
const majors = ref([])
const classes = ref([])
const assessmentMethods = ref([])
const courseCategories = ref([])
const semesterOptions = ref([])
const loading = ref(false)
const saving = ref(false)
const classLoading = ref(false)
const form = reactive({
  name: '',
  semester: '',
  assessmentMethod: '',
  courseNo: '',
  majorCode: '',
  departmentId: '',
  classId: '',
  categoryId: ''
})
const majorOptions = computed(() => majors.value.map(item => ({
  ...item,
  displayLabel: `${item.courseNo} · 考研代码 ${item.code} · ${item.name}`
})))
const selectedMajor = computed(() => majors.value.find(item =>
  item.code === form.majorCode && item.courseNo === form.courseNo
))
const classOptions = computed(() => classes.value.map(item => ({
  ...item,
  displayLabel: `${item.classNumber}班`
})))
const selectedClass = computed(() => classes.value.find(item => item.id === form.classId))

onLoad(options => {
  courseId.value = options.courseId || ''
  load()
})

async function load() {
  if (!courseId.value || !requireSession() || loading.value) return
  loading.value = true
  try {
    const [detail, majorItems, assessmentItems, categoryItems, semesterItems] = await Promise.all([
      api.get(`/courses/${encodeURIComponent(courseId.value)}`),
      api.get('/catalog/MAJOR'),
      api.get('/catalog/ASSESSMENT_METHOD'),
      api.get('/catalog/CATEGORY'),
      api.get('/catalog/SEMESTER')
    ])
    course.value = detail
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
    Object.assign(form, {
      name: detail.name || '',
      semester: detail.semester || '',
      assessmentMethod: detail.assessmentMethod || '',
      courseNo: detail.courseNo || '',
      majorCode: detail.majorCode || '',
      departmentId: detail.departmentId || '',
      classId: detail.classId || '',
      categoryId: detail.categoryId || ''
    })
    if (!['DRAFT', 'REJECTED'].includes(detail.status)) {
      uni.showToast({ title: '当前课程状态不可编辑', icon: 'none' })
      relaunch('courseDetail', { courseId: courseId.value })
      return
    }
    await loadClasses(detail.classId)
  } catch (error) {
    notifyError(error)
  } finally {
    loading.value = false
  }
}

async function loadClasses(selectedClassId = '') {
  if (!selectedMajor.value) return
  classLoading.value = true
  try {
    const result = await api.get(`/catalog/CLASS?majorId=${encodeURIComponent(selectedMajor.value.id)}`)
    classes.value = Array.isArray(result) ? result.filter(item =>
      item.status === 1 || item.id === selectedClassId
    ) : []
  } catch (error) {
    notifyError(error)
  } finally {
    classLoading.value = false
  }
}

async function selectMajor(majorId) {
  const major = majors.value.find(item => item.id === majorId)
  form.classId = ''
  classes.value = []
  if (!major) {
    form.courseNo = ''
    form.majorCode = ''
    form.departmentId = ''
    return
  }
  form.courseNo = major.courseNo
  form.majorCode = major.code
  form.departmentId = major.departmentId
  await loadClasses()
}

async function saveCourse() {
  if (saving.value) return
  if (!form.name.trim() || !form.semester.trim()) {
    return uni.showToast({ title: '课程名称和学期不能为空', icon: 'none' })
  }
  if (!selectedMajor.value) {
    return uni.showToast({ title: '请先选择专业', icon: 'none' })
  }
  if (!selectedClass.value) {
    return uni.showToast({ title: '请选择该专业下的有效教学班', icon: 'none' })
  }
  if (!form.categoryId) {
    return uni.showToast({ title: '请选择课程分类', icon: 'none' })
  }
  saving.value = true
  try {
    await api.put(`/courses/${encodeURIComponent(courseId.value)}`, {
      name: form.name.trim(),
      courseNo: form.courseNo,
      majorCode: form.majorCode,
      departmentId: form.departmentId,
      classId: form.classId,
      categoryId: form.categoryId,
      semester: form.semester.trim(),
      assessmentMethod: form.assessmentMethod.trim()
    })
    uni.showToast({ title: '课程已保存为草稿', icon: 'success' })
    relaunch('courseDetail', { courseId: courseId.value })
  } catch (error) {
    notifyError(error)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <WebPageShell>
    <view class="app-shell">
      <view v-if="loading" class="loading">正在加载课程信息…</view>
      <view v-else-if="course" class="edit-card surface">
        <text class="card-title">编辑课程信息</text>
        <input v-model="form.name" data-testid="course-name" class="form-input" placeholder="课程名称" maxlength="200" />
        <SelectField
          test-id="course-major"
          :model-value="selectedMajor?.id || ''"
          :options="majorOptions"
          label-key="displayLabel"
          placeholder="选择所属专业"
          @change="selectMajor"
        />
        <SelectField
          test-id="course-class"
          :model-value="form.classId"
          :options="classOptions"
          label-key="displayLabel"
          :disabled="!selectedMajor || classLoading || !classOptions.length"
          :placeholder="!selectedMajor ? '请先选择专业' : classLoading ? '正在加载教学班…' : '选择教学班'"
          @change="form.classId = $event"
        />
        <view v-if="semesterOptions.length" class="semester-options">
          <text v-for="item in semesterOptions" :key="item.id" :class="['semester-chip', { selected: form.semester === item.name }]" @tap="form.semester = item.name">{{ item.name }}</text>
        </view>
        <input v-model="form.semester" data-testid="course-semester" class="form-input" placeholder="学期，例如 2026 秋季" maxlength="50" />
        <SelectField
          test-id="course-category"
          :model-value="form.categoryId"
          :options="courseCategories"
          placeholder="选择课程分类"
          @change="form.categoryId = $event"
        />
        <SelectField
          test-id="course-assessment"
          :model-value="form.assessmentMethod"
          :options="assessmentMethods"
          value-key="name"
          placeholder="选择考核方式（选填）"
          @change="form.assessmentMethod = $event"
        />
        <view class="edit-actions">
          <button data-testid="course-edit-cancel" class="secondary-button" @tap="relaunch('courseDetail', { courseId })">取消</button>
          <button data-testid="course-save-draft" class="primary-button" :loading="saving" @tap="saveCourse">保存草稿</button>
        </view>
      </view>
    </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.edit-card { max-width: 760px; margin: 0 auto; padding: 26px; }
.semester-options { display: flex; flex-wrap: wrap; gap: 8rpx; margin: 8rpx 0 12rpx; }
.semester-chip { padding: 8rpx 14rpx; border: 1rpx solid #d8dde2; border-radius: 24rpx; color: #818589; font-size: 16rpx; }
.semester-chip.selected { border-color: #98a2ab; background: #e9edf1; color: #525e69; }
.card-title { display: block; margin-bottom: 18px; color: var(--brand); font: 500 24px Georgia, serif; }
.edit-actions { display: flex; justify-content: flex-end; gap: 12px; margin-top: 18px; }
@media (max-width: 640px) {
  .edit-card { padding: 20rpx; }
  .edit-actions { justify-content: stretch; }
  .edit-actions button { flex: 1; }
}
</style>
