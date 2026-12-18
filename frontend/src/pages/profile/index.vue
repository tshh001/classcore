<script setup>
import { onShow } from '@dcloudio/uni-app'
import { computed, reactive, ref } from 'vue'
import { api, clearSession } from '../../services/api'
import { notifyError, requireSession, roleLabel } from '../../services/format'
import { pagedUrl, usePagedList } from '../../services/pagination'
import { usePageTransition } from '../../services/page-transition'

const user = ref(uni.getStorageSync('currentUser') || {})
const pageEntering = usePageTransition()
const departments = ref([])
const majors = ref([])
const titles = ref([])
const feedbackPage = usePagedList(10)
const feedback = feedbackPage.items
const feedbackHasMore = feedbackPage.hasMore
const feedbackLoading = feedbackPage.loading
const feedbackTotal = feedbackPage.total
const feedbackOpen = ref(false)
const saving = ref(false)
const profile = reactive({ name: '', departmentId: '', majorId: '', classId: '', title: '', contact: '' })
const isStudent = computed(() => (user.value.roles || []).includes('student'))
const availableMajors = computed(() => majors.value.filter(item =>
  item.departmentId === profile.departmentId && item.status === 1
))
const selectedMajor = computed(() => availableMajors.value.find(item => item.id === profile.majorId))
const classes = ref([])
const availableClasses = computed(() => classes.value.filter(item =>
  item.status === 1 || item.id === user.value.classId
))
const selectedClass = computed(() => availableClasses.value.find(item => item.id === profile.classId))
const canHaveTitle = computed(() => (user.value.roles || []).some(role => ['teacher', 'admin'].includes(role)))
const password = reactive({ oldPassword: '', newPassword: '' })
const feedbackForm = reactive({ category: 'SUGGESTION', content: '' })

onShow(load)

async function load() {
  if (!requireSession()) return
  const feedbackRequest = loadFeedback(true).catch(notifyError)
  const catalogRequest = Promise.all([
    api.get('/catalog/DEPARTMENT'),
    api.get('/catalog/TITLE'),
    api.get('/catalog/MAJOR')
  ]).then(([departmentItems, titleItems, majorItems]) => {
    departments.value = Array.isArray(departmentItems) ? departmentItems : []
    titles.value = Array.isArray(titleItems) ? titleItems : []
    majors.value = Array.isArray(majorItems) ? majorItems : []
  }).catch(notifyError)
  try {
    const profileData = await api.get('/users/me')
    user.value = profileData
    uni.setStorageSync('currentUser', profileData)
    Object.assign(profile, {
      name: profileData.name || '',
      departmentId: profileData.departmentId || '',
      majorId: (profileData.roles || []).includes('student') ? profileData.majorId || '' : '',
      classId: (profileData.roles || []).includes('student') ? profileData.classId || '' : '',
      title: profileData.title || '',
      contact: profileData.contact || ''
    })
    await loadProfileClasses(profile.majorId)
  } catch (error) { notifyError(error) }
  await Promise.all([feedbackRequest, catalogRequest])
}

function selectProfileDepartment(event) {
  profile.departmentId = departments.value[Number(event.detail.value)]?.id || ''
  profile.majorId = ''
  profile.classId = ''
  classes.value = []
}

async function selectProfileMajor(event) {
  profile.majorId = availableMajors.value[Number(event.detail.value)]?.id || ''
  profile.classId = ''
  await loadProfileClasses(profile.majorId)
}

async function loadProfileClasses(majorId) {
  if (!majorId) {
    classes.value = []
    return
  }
  const items = await api.get(`/catalog/CLASS?majorId=${encodeURIComponent(majorId)}`)
  classes.value = Array.isArray(items) ? items : []
  if (user.value.majorId === majorId && user.value.classId
      && !classes.value.some(item => item.id === user.value.classId)) {
    classes.value.unshift({
      id: user.value.classId,
      classNumber: user.value.classNumber,
      status: 0
    })
  }
}

function selectProfileClass(event) {
  profile.classId = availableClasses.value[Number(event.detail.value)]?.id || ''
}

function loadFeedback(reset = false) {
  return feedbackPage.load((pageNum, pageSize) => api.get(pagedUrl('/feedback/mine', pageNum, pageSize)), reset)
}

async function loadMoreFeedback() {
  try { await loadFeedback() }
  catch (error) { notifyError(error) }
}

async function saveProfile() {
  saving.value = true
  try {
    const updated = await api.put('/users/me', { ...profile })
    user.value = { ...user.value, ...updated }
    uni.setStorageSync('currentUser', user.value)
    uni.showToast({ title: '资料已更新', icon: 'success' })
  } catch (error) { notifyError(error) }
  finally { saving.value = false }
}

async function updatePassword() {
  if (!password.oldPassword || password.newPassword.length < 8) {
    return uni.showToast({ title: '请输入旧密码和至少 8 位的新密码', icon: 'none' })
  }
  try {
    await api.put('/users/me/password', {
      oldPassword: password.oldPassword,
      newPassword: password.newPassword
    })
    clearSession()
    uni.reLaunch({ url: '/pages/login/index' })
  } catch (error) { notifyError(error) }
}

async function sendFeedback() {
  if (!feedbackForm.content.trim()) return uni.showToast({ title: '请填写反馈内容', icon: 'none' })
  try {
    await api.post('/feedback', { category: feedbackForm.category, content: feedbackForm.content.trim() })
    feedbackForm.content = ''
    feedbackOpen.value = false
    await load()
    uni.showToast({ title: '反馈已提交', icon: 'success' })
  } catch (error) { notifyError(error) }
}

// #ifdef MP-WEIXIN
async function bindWechat() {
  try {
    const result = await uni.login({ provider: 'weixin' })
    if (!result.code) throw new Error('暂时无法获取微信授权码')
    await api.post('/auth/wechat/bind', { code: result.code })
    uni.setStorageSync('wechatBound', true)
    uni.showToast({ title: '微信账号已绑定', icon: 'success' })
  } catch (error) { notifyError(error) }
}
// #endif

async function logout() {
  try { await api.post('/auth/logout') }
  catch (error) { notifyError(error) }
  clearSession()
  uni.reLaunch({ url: '/pages/login/index' })
}
</script>

<template>
  <view :class="['app-shell', 'profile-page', { 'page-entering': pageEntering }]">
    <view class="eyebrow">YOUR ACCOUNT</view>
    <text class="display-title">让个人空间，属于你。</text>
    <view class="profile-identity surface">
      <view class="avatar">{{ (user.name || '知').charAt(0) }}</view>
      <view class="identity-copy"><text class="identity-name">{{ user.name || user.account }}</text><text class="muted">{{ user.account }}</text></view>
      <text class="role">{{ (user.roles || []).map(roleLabel).join(' · ') || '未分配角色' }}</text>
    </view>

    <view class="surface profile-details">
      <view class="profile-detail-row"><text>学院</text><text>{{ user.department || '未选择' }}</text></view>
      <view v-if="canHaveTitle" class="profile-detail-row"><text>职称</text><text>{{ user.title || '未选择' }}</text></view>
      <view v-if="isStudent" class="profile-detail-row"><text>专业</text><text>{{ user.major || '未选择' }}</text></view>
      <view v-if="isStudent" class="profile-detail-row"><text>班级</text><text>{{ user.classNumber ? `${user.classNumber} 班` : (user.className || '未填写') }}</text></view>
    </view>

    <view class="surface form-card profile-form-card">
      <text class="section-title">个人资料</text>
      <input v-model="profile.name" class="form-input" placeholder="姓名" maxlength="100" />
      <picker
        :range="departments"
        range-key="name"
        :value="Math.max(0, departments.findIndex(item => item.id === profile.departmentId))"
        @change="selectProfileDepartment"
      >
        <view class="form-input picker-value">{{ user.departmentId === profile.departmentId ? (user.department || '选择学院（选填）') : (departments.find(item => item.id === profile.departmentId)?.name || '选择学院（选填）') }}⌄</view>
      </picker>
      <template v-if="isStudent">
        <text class="field-label">专业名</text>
        <picker
          v-if="profile.departmentId"
          :range="availableMajors"
          range-key="name"
          :value="Math.max(0, availableMajors.findIndex(item => item.id === profile.majorId))"
          @change="selectProfileMajor"
        >
          <view class="form-input picker-value">{{ selectedMajor?.name || (profile.majorId === user.majorId ? user.major : '') || '选择本学院专业' }}⌄</view>
        </picker>
        <view v-else class="form-input picker-value muted">请先选择学院</view>
        <text class="field-label">班级</text>
        <picker
          v-if="profile.majorId"
          :range="availableClasses"
          range-key="classNumber"
          :value="Math.max(0, availableClasses.findIndex(item => item.id === profile.classId))"
          @change="selectProfileClass"
        >
          <view class="form-input picker-value">{{ selectedClass ? `${selectedClass.classNumber}班` : '选择本专业班级（选填）' }}⌄</view>
        </picker>
        <view v-else class="form-input picker-value muted">请先选择专业</view>
      </template>
      <picker
        v-if="canHaveTitle"
        :range="titles"
        range-key="name"
        :value="Math.max(0, titles.findIndex(item => item.name === profile.title))"
        @change="profile.title = titles[Number($event.detail.value)]?.name || ''"
      >
        <view class="form-input picker-value">{{ profile.title || '选择职称（选填）' }}⌄</view>
      </picker>
      <input
        v-model="profile.contact"
        class="form-input"
        type="text"
        name="profile-contact"
        autocomplete="off"
        placeholder="联系方式"
        maxlength="255"
      />
      <button class="primary-button" :loading="saving" @tap="saveProfile">保存资料</button>
    </view>

    <view class="surface form-card password-form-card">
      <text class="section-title">更新密码</text>
      <input
        v-model="password.oldPassword"
        class="form-input"
        name="current-password"
        autocomplete="current-password"
        password
        placeholder="当前密码"
        maxlength="72"
      />
      <input
        v-model="password.newPassword"
        class="form-input"
        name="new-password"
        autocomplete="new-password"
        password
        placeholder="新密码，至少 8 位"
        maxlength="72"
      />
      <button class="secondary-button" @tap="updatePassword">更新密码并重新登录</button>
    </view>

    <!-- #ifdef MP-WEIXIN -->
    <view class="surface setting-row" @tap="bindWechat"><text>绑定微信登录</text><text class="arrow">↗</text></view>
    <!-- #endif -->

    <view class="surface form-card">
      <view class="row-between"><text class="section-title">意见反馈</text><text class="text-action" @tap="feedbackOpen = !feedbackOpen">写反馈</text></view>
      <template v-if="feedbackOpen">
        <picker :range="['SUGGESTION', 'BUG', 'OTHER']" @change="feedbackForm.category = ['SUGGESTION', 'BUG', 'OTHER'][Number($event.detail.value)]">
          <view class="form-input picker-value">反馈类型：{{ feedbackForm.category }}</view>
        </picker>
        <textarea v-model="feedbackForm.content" class="text-area" placeholder="告诉我们你的想法" maxlength="5000" />
        <button class="primary-button" @tap="sendFeedback">提交反馈</button>
      </template>
      <view v-for="item in feedback" :key="item.id" class="feedback-item">
        <text class="feedback-status">{{ item.status || '已收到' }}</text><text class="feedback-copy">{{ item.content }}</text>
        <text v-if="item.reply" class="feedback-reply">回复：{{ item.reply }}</text>
      </view>
      <view class="pagination-control">
        <button v-if="feedbackHasMore" class="secondary-button" :loading="feedbackLoading" @tap="loadMoreFeedback">加载更多反馈</button>
        <text v-else>已显示 {{ feedback.length }} / {{ feedbackTotal }} 条</text>
      </view>
    </view>
    <button class="logout-button" @tap="logout">退出当前账号</button>
  </view>
</template>

<style lang="scss" scoped>
.profile-page { padding-top: 42rpx; padding-bottom: 42rpx; }
.profile-identity { display: flex; align-items: center; margin: 20rpx 0; padding: 18rpx; }
.avatar { display: flex; width: 70rpx; height: 70rpx; align-items: center; justify-content: center; margin-right: 14rpx; border-radius: 50%; background: #e9eee5; color: var(--forest); font: 30rpx Georgia, serif; }
.identity-copy { display: flex; flex: 1; flex-direction: column; }
.identity-name { color: #38433a; font-size: 23rpx; font-weight: 600; }
.muted { margin-top: 6rpx; color: #999b93; font-size: 17rpx; }
.role { color: var(--clay); font-size: 17rpx; }
.profile-details { margin: 14rpx 0; padding: 8rpx 18rpx; }
.profile-detail-row { display: flex; justify-content: space-between; gap: 20rpx; padding: 12rpx 0; color: #737970; font-size: 19rpx; }
.profile-detail-row + .profile-detail-row { border-top: 1rpx solid #efeee8; }
.profile-detail-row text:last-child { color: var(--forest); text-align: right; }
.form-card { margin-bottom: 14rpx; padding: 18rpx; }
.section-title { color: var(--forest); font: 500 24rpx Georgia, serif; }
.form-card .section-title { display: block; margin-bottom: 12rpx; }
.form-card button { margin-top: 8rpx; }
.setting-row { display: flex; justify-content: space-between; margin: 14rpx 0; padding: 20rpx; color: var(--forest); font-size: 21rpx; }
.arrow, .text-action { color: var(--clay); }
.text-action { font-size: 18rpx; }
.picker-value { display: flex; align-items: center; color: #777b74; }
.text-area { width: auto; min-height: 120rpx; margin: 12rpx 0; padding: 14rpx; border: 1rpx solid #e6e5dd; border-radius: 12rpx; background: #fcfbf7; font-size: 20rpx; }
.feedback-item { margin-top: 12rpx; padding-top: 12rpx; border-top: 1rpx solid #efeee8; }
.feedback-status { color: #73846f; font-size: 17rpx; }
.feedback-copy, .feedback-reply { display: block; margin-top: 7rpx; color: #737970; font-size: 18rpx; line-height: 1.5; }
.feedback-reply { color: var(--clay); }
.logout-button { margin-top: 20rpx; border: 1rpx solid #e3c9bf; border-radius: 14rpx; background: transparent; color: #a45e49; font-size: 20rpx; }
</style>
