<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { api } from '../services/api'
import { reportContent } from '../services/content-report'
import { notifyError, requireSession } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'

const discussionId = ref('')
const discussion = ref(null)
const postPage = usePagedList()
const posts = postPage.items
const postHasMore = postPage.hasMore
const postLoading = postPage.loading
const postTotal = postPage.total
const content = ref('')
const anonymous = ref(false)
const sending = ref(false)

onLoad(options => { discussionId.value = options.discussionId || '' })
onShow(load)

async function load(reset = true) {
  if (!discussionId.value || !requireSession()) return
  try {
    const [detail] = await Promise.all([
      api.get(`/discussions/${encodeURIComponent(discussionId.value)}`),
      postPage.load((pageNum, pageSize) => api.get(pagedUrl(
        `/discussions/${encodeURIComponent(discussionId.value)}/posts`,
        pageNum,
        pageSize
      )), reset)
    ])
    discussion.value = detail
  } catch (error) { notifyError(error) }
}

async function loadMorePosts() {
  try {
    await postPage.load((pageNum, pageSize) => api.get(pagedUrl(
      `/discussions/${encodeURIComponent(discussionId.value)}/posts`,
      pageNum,
      pageSize
    )))
  } catch (error) { notifyError(error) }
}

async function publishPost() {
  if (!content.value.trim() || sending.value) return
  sending.value = true
  try {
    await api.post(`/discussions/${encodeURIComponent(discussionId.value)}/posts`, {
      content: content.value.trim(),
      anonymous: anonymous.value
    })
    content.value = ''
    await load()
  } catch (error) { notifyError(error) }
  finally { sending.value = false }
}

async function toggleLike(post) {
  try {
    await api.put(`/discussion-posts/${encodeURIComponent(post.id)}/like`, { liked: !post.liked })
    post.liked = !post.liked
    post.likeCount = Math.max(0, (post.likeCount || 0) + (post.liked ? 1 : -1))
  } catch (error) { notifyError(error) }
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell discussion-detail">
    <view v-if="discussion">
      <view class="eyebrow">OPEN DISCUSSION</view>
      <text class="display-title">{{ discussion.title }}</text>
      <view class="surface prompt"><text class="prompt-label">研讨说明</text><text class="prompt-copy">{{ discussion.requirement || '分享你的观察、问题与思考。' }}</text></view>
      <view class="row-between post-heading"><text class="section-title">同学们的想法</text><text class="muted">{{ postTotal }} 条发言</text></view>
      <view v-for="post in posts" :key="post.id" class="surface post-card">
        <view class="row-between"><text class="display-name">{{ post.displayName || '课程成员' }}</text><text class="post-date">{{ post.createdAt }}</text></view>
        <text class="post-copy">{{ post.content }}</text>
        <view class="post-actions">
          <text class="like-action" @tap="toggleLike(post)">{{ post.liked ? '♥' : '♡' }} {{ post.likeCount || 0 }} 赞同</text>
          <text class="report-action" @tap="reportContent('DISCUSSION_POST', post.id)">举报</text>
        </view>
      </view>
      <view v-if="!posts.length" class="surface empty">做第一个分享想法的人。</view>
      <view class="pagination-control">
        <button v-if="postHasMore" class="secondary-button" :loading="postLoading" @tap="loadMorePosts">加载更多发言</button>
        <text v-else>已显示 {{ posts.length }} / {{ postTotal }} 条</text>
      </view>
      <view v-if="discussion.status !== 'CLOSED'" class="surface composer">
        <textarea v-model="content" class="text-area" placeholder="写下你的想法…" maxlength="5000" />
        <view class="row-between composer-actions">
          <label><switch :checked="anonymous" color="#57705d" @change="anonymous = $event.detail.value" />匿名发言</label>
          <button class="primary-button" :loading="sending" @tap="publishPost">发布</button>
        </view>
      </view>
    </view>
    <view v-else class="loading">正在打开研讨…</view>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.discussion-detail { padding-top: 40rpx; padding-bottom: 40rpx; }
.display-title { line-height: 1.25; }
.prompt { margin-top: 20rpx; padding: 19rpx; }
.prompt-label { display: block; color: var(--clay); font-size: 18rpx; }
.prompt-copy { display: block; margin-top: 9rpx; color: #616960; font-size: 20rpx; line-height: 1.55; }
.post-heading { align-items: baseline; margin: 28rpx 0 13rpx; }
.section-title { color: var(--forest); font: 500 28rpx Georgia, serif; }
.muted, .post-date { color: #999b93; font-size: 16rpx; }
.post-card { margin-bottom: 12rpx; padding: 18rpx; }
.display-name { color: #465148; font-size: 20rpx; font-weight: 600; }
.post-copy { display: block; margin: 13rpx 0; color: #5b625b; font-size: 21rpx; line-height: 1.6; white-space: pre-wrap; }
.like-action { color: #a4614c; font-size: 18rpx; }
.post-actions { display: flex; align-items: center; gap: 18rpx; }
.report-action { color: #8b8f87; font-size: 17rpx; }
.empty { padding: 32rpx; color: #91958d; text-align: center; }
.composer { margin-top: 20rpx; padding: 16rpx; }
.text-area { width: auto; min-height: 150rpx; padding: 12rpx; font-size: 20rpx; }
.composer-actions { align-items: center; }
.composer-actions label { display: flex; align-items: center; color: #687067; font-size: 18rpx; }
.composer-actions switch { margin-left: -10rpx; transform: scale(.78); }
.composer-actions button { min-width: 180rpx; }
.loading { padding: 40rpx; color: #92958d; text-align: center; }
</style>
