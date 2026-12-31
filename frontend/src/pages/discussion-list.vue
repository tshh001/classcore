<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { computed, reactive, ref } from 'vue'
import { api } from '../services/api'
import { canManageCourse, notifyError, requireSession } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'
import { navigate } from '../services/router'

const courseId = ref('')
const course = ref(null)
const discussionPage = usePagedList()
const discussions = discussionPage.items
const hasMore = discussionPage.hasMore
const loading = discussionPage.loading
const total = discussionPage.total
const creating = ref(false)
const form = reactive({ title: '', requirement: '', anonymousEnabled: false, startsAt: '', endsAt: '' })
const canManage = computed(() => canManageCourse(course.value, 'discussion.manage'))

onLoad(options => { courseId.value = options.courseId || '' })
onShow(load)

async function load(reset = true) {
  if (!courseId.value || !requireSession()) return
  try {
    const [_, courseInfo] = await Promise.all([
      discussionPage.load((pageNum, pageSize) => api.get(pagedUrl(
        `/courses/${encodeURIComponent(courseId.value)}/discussions`,
        pageNum,
        pageSize
      )), reset),
      api.get(`/courses/${encodeURIComponent(courseId.value)}`)
    ])
    course.value = courseInfo
  } catch (error) { notifyError(error) }
}

function open(item) {
  navigate('discussionDetail', { discussionId: item.id })
}

async function createDiscussion() {
  if (!form.title.trim()) return uni.showToast({ title: '请填写研讨主题', icon: 'none' })
  try {
    const result = await api.post(`/courses/${encodeURIComponent(courseId.value)}/discussions`, {
      title: form.title.trim(),
      requirement: form.requirement.trim(),
      anonymousEnabled: form.anonymousEnabled,
      startsAt: form.startsAt || null,
      endsAt: form.endsAt || null
    })
    await api.post(`/discussions/${encodeURIComponent(result.id)}/publish`)
    Object.assign(form, { title: '', requirement: '', anonymousEnabled: false, startsAt: '', endsAt: '' })
    creating.value = false
    await load()
  } catch (error) { notifyError(error) }
}

async function closeDiscussion(item) {
  try {
    await api.post(`/discussions/${encodeURIComponent(item.id)}/close`)
    await load()
  } catch (error) { notifyError(error) }
}

async function toggleDiscussionPin(item) {
  try {
    await api.put(`/discussions/${encodeURIComponent(item.id)}/pin`, { pinned: !item.pinned })
    item.pinned = !item.pinned
    await load()
  } catch (error) { notifyError(error) }
}

async function deleteDiscussion(item) {
  const confirmed = await new Promise(resolve => uni.showModal({
    title: '删除研讨',
    content: `删除「${item.title}」及其全部发言？该操作不可恢复。`,
    success: result => resolve(result.confirm),
    fail: () => resolve(false)
  }))
  if (!confirmed) return
  try {
    await api.delete(`/discussions/${encodeURIComponent(item.id)}`)
    await load()
    uni.showToast({ title: '研讨已删除', icon: 'success' })
  } catch (error) { notifyError(error) }
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell discussion-page">
    <view class="eyebrow">IDEAS IN CONVERSATION</view>
    <text class="display-title">让想法，彼此照亮。</text>
    <text class="subtitle">围绕课程主题，展开有质量的交流。</text>
    <view class="discussion-list">
      <view v-for="item in discussions" :key="item.id" data-testid="discussion-card" class="surface discussion-card" @tap="open(item)">
        <view class="row-between"><text class="status">{{ item.status === 'PUBLISHED' ? '开放讨论' : item.status === 'CLOSED' ? '已关闭' : item.status === 'DRAFT' ? '草稿' : item.status || '研讨' }}</text><text v-if="item.pinned" class="pin">置顶</text></view>
        <text class="discussion-title">{{ item.title }}</text>
        <text class="requirement">{{ item.requirement || '期待你的观点与思考。' }}</text>
        <view class="row-between meta"><text>{{ item.startsAt || '随时参与' }}{{ item.endsAt ? ` · 截止 ${item.endsAt}` : '' }}</text><text class="arrow">↗</text></view>
        <view v-if="canManage" class="discussion-management">
          <button v-if="item.status !== 'CLOSED'" data-testid="discussion-close" class="secondary-button close-button" @tap.stop="closeDiscussion(item)">结束讨论</button>
          <button data-testid="discussion-pin" class="secondary-button close-button" @tap.stop="toggleDiscussionPin(item)">{{ item.pinned ? '取消置顶' : '置顶' }}</button>
          <button data-testid="discussion-delete" class="secondary-button close-button danger-button" @tap.stop="deleteDiscussion(item)">删除</button>
        </view>
      </view>
    </view>
    <view v-if="!discussions.length" class="surface empty">还没有发布的研讨主题。</view>
    <view class="pagination-control">
      <button v-if="hasMore" class="secondary-button" :loading="loading" @tap="load(false)">加载更多研讨</button>
      <text v-else>已显示 {{ discussions.length }} / {{ total }} 条</text>
    </view>
    <button v-if="canManage" data-testid="discussion-create-toggle" class="primary-button create-button" @tap="creating = !creating">＋ 发起研讨</button>
    <view v-if="creating" class="surface create-card">
      <text class="form-title">新的研讨主题</text>
      <input v-model="form.title" data-testid="discussion-title" class="form-input" placeholder="主题名称" maxlength="200" />
      <textarea v-model="form.requirement" data-testid="discussion-requirement" class="text-area" placeholder="写下讨论说明和发言要求" maxlength="5000" />
      <input v-model="form.startsAt" class="form-input" placeholder="开始时间（可选，YYYY-MM-DDTHH:mm:ss）" />
      <input v-model="form.endsAt" class="form-input" placeholder="截止时间（可选，YYYY-MM-DDTHH:mm:ss）" />
      <label class="toggle-row"><switch :checked="form.anonymousEnabled" color="#576470" @change="form.anonymousEnabled = $event.detail.value" />允许匿名展示</label>
      <button data-testid="discussion-create-submit" class="primary-button" @tap="createDiscussion">发布研讨</button>
    </view>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.discussion-page { padding-top: 42rpx; }
.subtitle { display: block; margin-top: -12rpx; color: var(--muted); font-size: 21rpx; }
.discussion-list { display: flex; flex-direction: column; gap: 14rpx; margin-top: 23rpx; }
.discussion-card { padding: 21rpx; }
.status { color: #64717d; font-size: 18rpx; }
.pin { color: var(--secondary); font-size: 18rpx; }
.discussion-title { display: block; margin: 15rpx 0 10rpx; color: #343a40; font: 500 29rpx/1.35 Georgia, serif; }
.requirement { display: -webkit-box; overflow: hidden; color: #7d8286; font-size: 19rpx; line-height: 1.5; -webkit-box-orient: vertical; -webkit-line-clamp: 2; }
.meta { margin-top: 17rpx; color: #93979b; font-size: 17rpx; }
.arrow { color: var(--secondary); font-size: 25rpx; }
.close-button { min-height: 60rpx; margin-top: 14rpx; font-size: 18rpx; }
.discussion-management { display: flex; gap: 10rpx; }
.discussion-management button { flex: 1; min-width: 0; }
.danger-button { border-color: #64819c; background: #f9fafb; color: #556e85; }
.empty { margin-top: 20rpx; padding: 35rpx; color: #8d9195; text-align: center; }
.create-button { margin-top: 22rpx; }
.create-card { margin-top: 14rpx; padding: 20rpx; }
.form-title { display: block; margin-bottom: 12rpx; color: var(--brand); font-size: 23rpx; font-weight: 600; }
.text-area { width: auto; min-height: 140rpx; margin: 12rpx 0; padding: 15rpx; border: 1rpx solid #dde2e6; border-radius: 12rpx; background: #f8fafb; font-size: 20rpx; }
.toggle-row { display: flex; align-items: center; margin: 12rpx 0; color: #606467; font-size: 19rpx; }
.toggle-row switch { margin-left: -10rpx; transform: scale(.8); }
</style>
