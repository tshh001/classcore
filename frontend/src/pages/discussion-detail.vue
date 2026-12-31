<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { computed, ref } from 'vue'
import { api } from '../services/api'
import { reportContent } from '../services/content-report'
import { canManageCourse, notifyError, requireSession } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'
import { navigate } from '../services/router'

const discussionId = ref('')
const discussion = ref(null)
const course = ref(null)
const postPage = usePagedList()
const posts = postPage.items
const postHasMore = postPage.hasMore
const postLoading = postPage.loading
const postTotal = postPage.total
const content = ref('')
const anonymous = ref(false)
const sending = ref(false)
const replyTo = ref(null)
const canManage = computed(() => canManageCourse(course.value, 'discussion.manage'))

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
    if (detail.courseId) course.value = await api.get(`/courses/${encodeURIComponent(detail.courseId)}`)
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
      anonymous: anonymous.value,
      parentId: replyTo.value?.id || null
    })
    content.value = ''
    replyTo.value = null
    await load()
  } catch (error) { notifyError(error) }
  finally { sending.value = false }
}

function startReply(post) {
  replyTo.value = post
  anonymous.value = false
}

async function toggleLike(post) {
  try {
    await api.put(`/discussion-posts/${encodeURIComponent(post.id)}/like`, { liked: !post.liked })
    post.liked = !post.liked
    post.likeCount = Math.max(0, (post.likeCount || 0) + (post.liked ? 1 : -1))
  } catch (error) { notifyError(error) }
}

async function togglePostPin(post) {
  try {
    await api.put(`/discussion-posts/${encodeURIComponent(post.id)}/pin`, { pinned: !post.pinned })
    post.pinned = !post.pinned
  } catch (error) { notifyError(error) }
}

async function deleteDiscussion() {
  const confirmed = await new Promise(resolve => uni.showModal({
    title: '删除研讨',
    content: '删除后主题和全部发言不可恢复，是否继续？',
    success: result => resolve(result.confirm),
    fail: () => resolve(false)
  }))
  if (!confirmed) return
  try {
    await api.delete(`/discussions/${encodeURIComponent(discussionId.value)}`)
    navigate('discussionList', { courseId: discussion.value.courseId })
  } catch (error) { notifyError(error) }
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell discussion-detail">
    <view v-if="discussion">
      <view class="eyebrow">OPEN DISCUSSION</view>
      <text class="display-title">{{ discussion.title }}</text>
      <view v-if="discussion.endsAt" class="surface deadline-note">研讨截止：{{ discussion.endsAt }}</view>
      <view class="surface prompt"><text class="prompt-label">研讨说明</text><text class="prompt-copy">{{ discussion.requirement || '分享你的观察、问题与思考。' }}</text></view>
      <view v-if="canManage" class="management-row">
        <button data-testid="discussion-delete" class="secondary-button" @tap="deleteDiscussion">删除研讨</button>
      </view>
      <view class="row-between post-heading"><text class="section-title">同学们的想法</text><text class="muted">{{ postTotal }} 条发言</text></view>
      <view v-for="post in posts" :key="post.id" data-testid="discussion-post" class="surface post-card">
        <view class="row-between"><text class="display-name">{{ post.displayName || '课程成员' }}</text><text class="post-date">{{ post.createdAt }}</text></view>
        <text v-if="post.authorTitle || post.authorDepartment || post.authorContact" class="author-meta">{{ [post.authorDepartment, post.authorTitle, post.authorContact].filter(Boolean).join(' · ') }}</text>
        <text class="post-copy">{{ post.content }}</text>
        <view class="post-actions">
          <text data-testid="discussion-like" class="like-action" @tap="toggleLike(post)">{{ post.liked ? '♥' : '♡' }} {{ post.likeCount || 0 }} 赞同</text>
          <text data-testid="discussion-reply" class="reply-action" @tap="startReply(post)">回复</text>
          <text v-if="canManage" data-testid="discussion-post-pin" class="report-action" @tap="togglePostPin(post)">{{ post.pinned ? '取消置顶' : '置顶' }}</text>
          <text data-testid="discussion-post-report" class="report-action" @tap="reportContent('DISCUSSION_POST', post.id)">举报</text>
        </view>
      </view>
      <view v-if="!posts.length" class="surface empty">做第一个分享想法的人。</view>
      <view class="pagination-control">
        <button v-if="postHasMore" class="secondary-button" :loading="postLoading" @tap="loadMorePosts">加载更多发言</button>
        <text v-else>已显示 {{ posts.length }} / {{ postTotal }} 条</text>
      </view>
      <view v-if="discussion.status === 'PUBLISHED'" class="surface composer">
        <view v-if="replyTo" class="reply-note"><text>回复 {{ replyTo.displayName || '该发言' }}</text><text class="cancel-reply" @tap="replyTo = null">取消</text></view>
        <textarea v-model="content" data-testid="discussion-compose" class="text-area" :placeholder="replyTo ? '写下你的回复…' : '写下你的想法…'" maxlength="5000" />
        <view class="row-between composer-actions">
          <label><switch :checked="anonymous" color="#576470" @change="anonymous = $event.detail.value" />匿名发言</label>
          <button data-testid="discussion-publish" class="primary-button" :loading="sending" @tap="publishPost">发布</button>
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
.prompt-label { display: block; color: var(--secondary); font-size: 18rpx; }
.prompt-copy { display: block; margin-top: 9rpx; color: #616568; font-size: 20rpx; line-height: 1.55; }
.post-heading { align-items: baseline; margin: 28rpx 0 13rpx; }
.section-title { color: var(--brand); font: 500 28rpx Georgia, serif; }
.muted, .post-date { color: #93979b; font-size: 16rpx; }
.post-card { margin-bottom: 12rpx; padding: 18rpx; }
.display-name { color: #464c51; font-size: 20rpx; font-weight: 600; }
.post-copy { display: block; margin: 13rpx 0; color: #5b5f62; font-size: 21rpx; line-height: 1.6; white-space: pre-wrap; }
.like-action { color: #5e7992; font-size: 18rpx; }
.reply-action { color: #5f6b76; font-size: 17rpx; }
.post-actions { display: flex; align-items: center; flex-wrap: wrap; gap: 18rpx; }
.author-meta { display: block; margin-top: 6rpx; color: #888c90; font-size: 16rpx; }
.deadline-note { margin-top: 14rpx; padding: 14rpx 18rpx; color: #50677c; font-size: 17rpx; }
.management-row { margin-top: 14rpx; }
.management-row button { min-height: 60rpx; font-size: 18rpx; }
.reply-note { display: flex; justify-content: space-between; margin-bottom: 10rpx; padding: 10rpx 14rpx; border-radius: 10rpx; background: #edf1f4; color: #59626b; font-size: 18rpx; }
.cancel-reply { color: #5e7992; }
.report-action { color: #878b8f; font-size: 17rpx; }
.empty { padding: 32rpx; color: #8d9195; text-align: center; }
.composer { margin-top: 20rpx; padding: 16rpx; }
.text-area { width: auto; min-height: 150rpx; padding: 12rpx; font-size: 20rpx; }
.composer-actions { align-items: center; }
.composer-actions label { display: flex; align-items: center; color: #686c6f; font-size: 18rpx; }
.composer-actions switch { margin-left: -10rpx; transform: scale(.78); }
.composer-actions button { min-width: 180rpx; }
.loading { padding: 40rpx; color: #8d9195; text-align: center; }
</style>
