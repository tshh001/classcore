<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { computed, reactive, ref } from 'vue'
import { api } from '../../services/api'
import { notifyError, requireSession } from '../../services/format'
import { pagedUrl, usePagedList } from '../../services/pagination'

const courseId = ref('')
const course = ref(null)
const discussionPage = usePagedList()
const discussions = discussionPage.items
const hasMore = discussionPage.hasMore
const loading = discussionPage.loading
const total = discussionPage.total
const creating = ref(false)
const form = reactive({ title: '', requirement: '', anonymousEnabled: false })
const canManage = computed(() => {
  const user = uni.getStorageSync('currentUser') || {}
  return (user.roles || []).includes('admin') || course.value?.teacherId === user.id
})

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
  uni.navigateTo({ url: `/pages/discussion-detail/index?discussionId=${encodeURIComponent(item.id)}` })
}

async function createDiscussion() {
  if (!form.title.trim()) return uni.showToast({ title: '请填写研讨主题', icon: 'none' })
  try {
    const result = await api.post(`/courses/${encodeURIComponent(courseId.value)}/discussions`, {
      title: form.title.trim(),
      requirement: form.requirement.trim(),
      anonymousEnabled: form.anonymousEnabled
    })
    await api.post(`/discussions/${encodeURIComponent(result.id)}/publish`)
    Object.assign(form, { title: '', requirement: '', anonymousEnabled: false })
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
</script>

<template>
  <view class="app-shell discussion-page">
    <view class="eyebrow">IDEAS IN CONVERSATION</view>
    <text class="display-title">让想法，彼此照亮。</text>
    <text class="subtitle">围绕课程主题，展开有质量的交流。</text>
    <view class="discussion-list">
      <view v-for="item in discussions" :key="item.id" class="surface discussion-card" @tap="open(item)">
        <view class="row-between"><text class="status">{{ item.status === 'OPEN' ? '开放讨论' : item.status || '研讨' }}</text><text v-if="item.pinned" class="pin">置顶</text></view>
        <text class="discussion-title">{{ item.title }}</text>
        <text class="requirement">{{ item.requirement || '期待你的观点与思考。' }}</text>
        <view class="row-between meta"><text>{{ item.startsAt || '随时参与' }}</text><text class="arrow">↗</text></view>
        <button v-if="canManage && item.status !== 'CLOSED'" class="secondary-button close-button" @tap.stop="closeDiscussion(item)">结束讨论</button>
      </view>
    </view>
    <view v-if="!discussions.length" class="surface empty">还没有发布的研讨主题。</view>
    <view class="pagination-control">
      <button v-if="hasMore" class="secondary-button" :loading="loading" @tap="load(false)">加载更多研讨</button>
      <text v-else>已显示 {{ discussions.length }} / {{ total }} 条</text>
    </view>
    <button v-if="canManage" class="primary-button create-button" @tap="creating = !creating">＋ 发起研讨</button>
    <view v-if="creating" class="surface create-card">
      <text class="form-title">新的研讨主题</text>
      <input v-model="form.title" class="form-input" placeholder="主题名称" maxlength="200" />
      <textarea v-model="form.requirement" class="text-area" placeholder="写下讨论说明和发言要求" maxlength="5000" />
      <label class="toggle-row"><switch :checked="form.anonymousEnabled" color="#57705d" @change="form.anonymousEnabled = $event.detail.value" />允许匿名展示</label>
      <button class="primary-button" @tap="createDiscussion">发布研讨</button>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.discussion-page { padding-top: 42rpx; }
.subtitle { display: block; margin-top: -12rpx; color: var(--muted); font-size: 21rpx; }
.discussion-list { display: flex; flex-direction: column; gap: 14rpx; margin-top: 23rpx; }
.discussion-card { padding: 21rpx; }
.status { color: #647d67; font-size: 18rpx; }
.pin { color: var(--clay); font-size: 18rpx; }
.discussion-title { display: block; margin: 15rpx 0 10rpx; color: #344037; font: 500 29rpx/1.35 Georgia, serif; }
.requirement { display: -webkit-box; overflow: hidden; color: #81867d; font-size: 19rpx; line-height: 1.5; -webkit-box-orient: vertical; -webkit-line-clamp: 2; }
.meta { margin-top: 17rpx; color: #999b93; font-size: 17rpx; }
.arrow { color: var(--clay); font-size: 25rpx; }
.close-button { min-height: 60rpx; margin-top: 14rpx; font-size: 18rpx; }
.empty { margin-top: 20rpx; padding: 35rpx; color: #92958d; text-align: center; }
.create-button { margin-top: 22rpx; }
.create-card { margin-top: 14rpx; padding: 20rpx; }
.form-title { display: block; margin-bottom: 12rpx; color: var(--forest); font-size: 23rpx; font-weight: 600; }
.text-area { width: auto; min-height: 140rpx; margin: 12rpx 0; padding: 15rpx; border: 1rpx solid #e6e5dd; border-radius: 12rpx; background: #fcfbf7; font-size: 20rpx; }
.toggle-row { display: flex; align-items: center; margin: 12rpx 0; color: #62685f; font-size: 19rpx; }
.toggle-row switch { margin-left: -10rpx; transform: scale(.8); }
</style>
