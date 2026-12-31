<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { computed, ref } from 'vue'
import { api, download, preview, upload } from '../services/api'
import { canManageCourse, notifyError, requireSession } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'

const courseId = ref('')
const course = ref(null)
const materialPage = usePagedList()
const materials = materialPage.items
const hasMore = materialPage.hasMore
const loading = materialPage.loading
const total = materialPage.total
const busy = ref(false)
const visibility = ref('ALL')
const downloadable = ref(true)
const canManage = computed(() => canManageCourse(course.value, 'material.manage'))

onLoad(options => { courseId.value = options.courseId || '' })
onShow(load)

async function load(reset = true) {
  if (!courseId.value || !requireSession()) return
  try {
    const [_, courseInfo] = await Promise.all([
      materialPage.load((pageNum, pageSize) => api.get(pagedUrl(
        `/courses/${encodeURIComponent(courseId.value)}/materials`,
        pageNum,
        pageSize
      )), reset),
      api.get(`/courses/${encodeURIComponent(courseId.value)}`)
    ])
    course.value = courseInfo
  } catch (error) { notifyError(error) }
}

function chooseFile() {
  if (busy.value) return
  const options = {
    count: 1,
    success: async result => {
      const file = (result.tempFiles || [])[0]
      const path = file?.path || file?.tempFilePath
      if (!file || !path) return uni.showToast({ title: '无法读取所选文件', icon: 'none' })
      const name = file.name || file.namePath?.split('/').pop() || '课程资料'
      busy.value = true
      try {
        await upload(`/courses/${encodeURIComponent(courseId.value)}/materials`, path, {
          name,
          visibility: visibility.value,
          downloadable: String(downloadable.value)
        })
        await load()
        uni.showToast({ title: '资料上传完成', icon: 'success' })
      } catch (error) { notifyError(error) }
      finally { busy.value = false }
    },
    fail: error => {
      if (!String(error?.errMsg || '').toLowerCase().includes('cancel')) notifyError(error)
    }
  }
  // #ifdef MP-WEIXIN
  uni.chooseMessageFile(options)
  // #endif
  // #ifndef MP-WEIXIN
  uni.chooseFile(options)
  // #endif
}

async function openMaterial(material) {
  try {
    await download(`/materials/${encodeURIComponent(material.id)}/download`, material.name)
  } catch (error) { notifyError(error) }
}

async function previewMaterial(material) {
  try {
    await preview(`/materials/${encodeURIComponent(material.id)}/preview`, material.contentType)
  } catch (error) { notifyError(error) }
}

function isPreviewable(material) {
  const type = String(material.contentType || '').split(';', 1)[0].trim().toLowerCase()
  return type === 'application/pdf'
    || ['image/jpeg', 'image/png', 'image/gif', 'image/webp'].includes(type)
}

async function removeMaterial(material) {
  const confirmed = await new Promise(resolve => uni.showModal({
    title: '删除课程资料',
    content: `确认删除“${material.name}”？`,
    success: result => resolve(result.confirm),
    fail: () => resolve(false)
  }))
  if (!confirmed) return
  try {
    await api.delete(`/materials/${encodeURIComponent(material.id)}`)
    materials.value = materials.value.filter(item => item.id !== material.id)
    total.value = Math.max(0, total.value - 1)
  } catch (error) { notifyError(error) }
}

function sizeLabel(size) {
  if (!size) return '文件'
  return size < 1048576 ? `${Math.max(1, Math.round(size / 1024))} KB` : `${(size / 1048576).toFixed(1)} MB`
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell materials-page">
    <view class="eyebrow">COURSE MATERIALS</view>
    <text class="display-title">让资料，各得其所。</text>
    <text class="subtitle">课程文件统一存放，随时回到学习现场。</text>
    <view v-if="canManage" class="surface upload-card">
      <text class="upload-title">添加课程资料</text>
      <view class="options-row">
        <picker :range="['ALL', 'TEACHER']" @change="visibility = ['ALL', 'TEACHER'][Number($event.detail.value)]">
          <text class="setting-chip">可见范围：{{ visibility === 'ALL' ? '全体成员' : '仅教师' }}⌄</text>
        </picker>
        <label class="setting-chip"><switch :checked="downloadable" color="#576470" @change="downloadable = $event.detail.value" />允许下载</label>
      </view>
      <button data-testid="material-upload" class="primary-button" :loading="busy" @tap="chooseFile">选择文件并上传</button>
    </view>
    <view class="material-list">
      <view v-for="material in materials" :key="material.id" data-testid="material-card" class="surface material-card">
        <view class="file-mark">▤</view>
        <view class="file-copy">
          <text class="file-name">{{ material.name }}</text>
          <text class="file-meta">{{ sizeLabel(material.size) }} · {{ material.createdAt || '课程资料' }}</text>
        </view>
        <text v-if="material.downloadable" data-testid="material-download" class="open-action" @tap="openMaterial(material)">下载</text>
        <text v-else-if="isPreviewable(material)" data-testid="material-preview" class="open-action" @tap="previewMaterial(material)">预览</text>
        <text v-else class="file-meta">暂不支持预览</text>
        <text v-if="canManage" data-testid="material-delete" class="remove-action" @tap="removeMaterial(material)">删除</text>
      </view>
    </view>
    <view v-if="!materials.length" class="surface empty">还没有分享给课程的资料。</view>
    <view class="pagination-control">
      <button v-if="hasMore" class="secondary-button" :loading="loading" @tap="load(false)">加载更多资料</button>
      <text v-else>已显示 {{ materials.length }} / {{ total }} 份资料</text>
    </view>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.materials-page { padding-top: 42rpx; }
.subtitle { display: block; margin-top: -12rpx; color: var(--muted); font-size: 21rpx; }
.upload-card { margin-top: 22rpx; padding: 18rpx; }
.upload-title { display: block; margin-bottom: 12rpx; color: var(--brand); font-size: 22rpx; font-weight: 600; }
.options-row { display: flex; flex-wrap: wrap; gap: 10rpx; margin-bottom: 14rpx; }
.setting-chip { display: flex; min-height: 54rpx; align-items: center; padding: 5rpx 12rpx; border-radius: 12rpx; background: #ecf0f3; color: #73787c; font-size: 17rpx; }
.setting-chip switch { margin-left: -10rpx; transform: scale(.7); }
.material-list { display: flex; flex-direction: column; gap: 12rpx; margin-top: 18rpx; }
.material-card { display: flex; align-items: center; padding: 17rpx; }
.file-mark { display: flex; width: 58rpx; height: 66rpx; align-items: center; justify-content: center; margin-right: 14rpx; border-radius: 12rpx; background: #e5eaee; color: #636f7a; font-size: 28rpx; }
.file-copy { display: flex; min-width: 0; flex: 1; flex-direction: column; }
.file-name { overflow: hidden; color: #393e43; font-size: 20rpx; text-overflow: ellipsis; white-space: nowrap; }
.file-meta { margin-top: 7rpx; color: #93979b; font-size: 16rpx; }
.open-action, .remove-action { margin-left: 12rpx; color: var(--secondary); font-size: 18rpx; }
.remove-action { color: #64819c; }
.empty { margin-top: 20rpx; padding: 36rpx; color: #8d9195; text-align: center; }
</style>
