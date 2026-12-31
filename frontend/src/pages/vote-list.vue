<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { computed, reactive, ref } from 'vue'
import { api } from '../services/api'
import { canManageCourse, notifyError, requireSession } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'
import { navigate } from '../services/router'

const courseId = ref('')
const course = ref(null)
const votePage = usePagedList()
const votes = votePage.items
const hasMore = votePage.hasMore
const loading = votePage.loading
const total = votePage.total
const creating = ref(false)
const optionsText = ref('')
const form = reactive({ title: '', selectionMode: 'SINGLE', startsAt: '', endsAt: '' })
const canManage = computed(() => canManageCourse(course.value, 'vote.manage'))

onLoad(options => { courseId.value = options.courseId || '' })
onShow(load)

async function load(reset = true) {
  if (!courseId.value || !requireSession()) return
  try {
    const [_, courseInfo] = await Promise.all([
      votePage.load((pageNum, pageSize) => api.get(pagedUrl(
        `/courses/${encodeURIComponent(courseId.value)}/votes`,
        pageNum,
        pageSize
      )), reset),
      api.get(`/courses/${encodeURIComponent(courseId.value)}`)
    ])
    course.value = courseInfo
  } catch (error) { notifyError(error) }
}

function open(vote) {
  navigate('voteDetail', { voteId: vote.id })
}

async function createVote() {
  const options = optionsText.value.split(/\r?\n/).map(content => content.trim()).filter(Boolean).map(content => ({ content }))
  if (!form.title.trim() || options.length < 2) return uni.showToast({ title: '请填写标题和至少两个选项', icon: 'none' })
  try {
    await api.post(`/courses/${encodeURIComponent(courseId.value)}/votes`, {
      title: form.title.trim(),
      selectionMode: form.selectionMode,
      options,
      startsAt: form.startsAt || null,
      endsAt: form.endsAt || null
    })
    form.title = ''
    form.startsAt = ''
    form.endsAt = ''
    optionsText.value = ''
    creating.value = false
    await load()
  } catch (error) { notifyError(error) }
}

async function close(vote) {
  try {
    await api.post(`/votes/${encodeURIComponent(vote.id)}/close`)
    await load()
    uni.showToast({ title: '投票已结束', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function publish(vote) {
  try {
    await api.post(`/votes/${encodeURIComponent(vote.id)}/publish`)
    await load()
  } catch (error) { notifyError(error) }
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell vote-page">
    <view class="eyebrow">A VOICE IN THE ROOM</view>
    <text class="display-title">一起做出选择。</text>
    <text class="subtitle">看见彼此的想法，也听见自己的声音。</text>
    <view v-for="vote in votes" :key="vote.id" data-testid="vote-card" class="surface vote-card" @tap="open(vote)">
      <view class="row-between"><text class="status">{{ vote.status === 'OPEN' ? '正在进行' : vote.status }}</text><text class="mode">{{ vote.selectionMode === 'MULTIPLE' ? '多选' : '单选' }}</text></view>
      <text class="vote-title">{{ vote.title }}</text>
      <view class="row-between"><text class="muted">{{ vote.endsAt ? `截止 ${vote.endsAt}` : '参与课程投票' }}</text><text class="arrow">↗</text></view>
      <button v-if="canManage && vote.status === 'DRAFT'" data-testid="vote-publish" class="secondary-button publish-button" @tap.stop="publish(vote)">发布投票</button>
      <button v-if="canManage && vote.status === 'OPEN'" data-testid="vote-close" class="secondary-button publish-button" @tap.stop="close(vote)">结束投票</button>
    </view>
    <view v-if="!votes.length" class="surface empty">目前没有课程投票。</view>
    <view class="pagination-control">
      <button v-if="hasMore" class="secondary-button" :loading="loading" @tap="load(false)">加载更多投票</button>
      <text v-else>已显示 {{ votes.length }} / {{ total }} 条</text>
    </view>
    <button v-if="canManage" data-testid="vote-create-toggle" class="primary-button create-button" @tap="creating = !creating">＋ 创建投票</button>
    <view v-if="creating" class="surface create-card">
      <text class="form-title">新建投票草稿</text>
      <input v-model="form.title" data-testid="vote-title" class="form-input" placeholder="投票主题" maxlength="200" />
      <picker :range="['SINGLE', 'MULTIPLE']" @change="form.selectionMode = ['SINGLE', 'MULTIPLE'][Number($event.detail.value)]">
        <view class="form-input picker-value">选择方式：{{ form.selectionMode === 'SINGLE' ? '单选' : '多选' }}</view>
      </picker>
      <input v-model="form.startsAt" class="form-input" placeholder="开始时间（可选，YYYY-MM-DDTHH:mm:ss）" />
      <input v-model="form.endsAt" class="form-input" placeholder="截止时间（可选，YYYY-MM-DDTHH:mm:ss）" />
      <textarea v-model="optionsText" data-testid="vote-options" class="text-area" placeholder="每行一个选项，至少两项" />
      <button data-testid="vote-create-submit" class="primary-button" @tap="createVote">保存并发布草稿</button>
    </view>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.vote-page { padding-top: 42rpx; }
.subtitle { display: block; margin-top: -12rpx; color: var(--muted); font-size: 21rpx; }
.vote-card { margin-top: 14rpx; padding: 20rpx; }
.status { color: #65737f; font-size: 18rpx; }
.mode { color: #6a839a; font-size: 18rpx; }
.vote-title { display: block; margin: 15rpx 0; color: #373c41; font: 500 28rpx Georgia, serif; }
.muted { color: #909497; font-size: 17rpx; }
.arrow { color: var(--secondary); font-size: 25rpx; }
.publish-button { min-height: 60rpx; margin-top: 13rpx; font-size: 18rpx; }
.empty { margin-top: 20rpx; padding: 36rpx; color: #8d9195; text-align: center; }
.create-button { margin-top: 22rpx; }
.create-card { margin-top: 14rpx; padding: 20rpx; }
.form-title { display: block; margin-bottom: 12rpx; color: var(--brand); font-size: 23rpx; font-weight: 600; }
.picker-value { display: flex; align-items: center; color: #73787c; }
.text-area { width: auto; min-height: 140rpx; margin: 12rpx 0; padding: 15rpx; border: 1rpx solid #dde2e6; border-radius: 12rpx; background: #f8fafb; font-size: 20rpx; }
</style>
