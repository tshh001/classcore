<script setup>
import { onLoad } from '@dcloudio/uni-app'
import { computed, reactive, ref } from 'vue'
import { api } from '../../services/api'
import { notifyError } from '../../services/format'

const mode = ref('account')
const busy = ref(false)
const captcha = reactive({ captchaKey: '', captchaImg: '' })
const form = reactive({
  account: '',
  password: '',
  captchaCode: '',
  roleCode: 'student',
  department: '',
  departmentId: '',
  majorId: '',
  classId: '',
  title: '',
  className: ''
})
const departments = ref([])
const majors = ref([])
const classes = ref([])
const titles = ref([])
const registrationCatalogsLoaded = ref(false)
const registrationCatalogsLoading = ref(false)
const registrationRoles = [
  { code: 'student', label: '学生', description: '加入课程并参与学习活动' },
  { code: 'teacher', label: '教师', description: '创建课程并管理本人负责的课程' }
]

onLoad(() => {
  // #ifdef MP-WEIXIN
  mode.value = 'wechat'
  // #endif
  if (uni.getStorageSync('tokenValue')) {
    uni.switchTab({ url: '/pages/home/index' })
    return
  }
  refreshCaptcha()
})

async function refreshCaptcha() {
  try {
    Object.assign(captcha, await api.get('/user/captcha'))
    form.captchaCode = ''
  } catch (error) {
    notifyError(error)
  }
}

function changeMode(nextMode) {
  mode.value = nextMode
  if (nextMode === 'register') loadRegistrationCatalogs()
}

async function loadRegistrationCatalogs() {
  if (registrationCatalogsLoaded.value || registrationCatalogsLoading.value) return
  registrationCatalogsLoading.value = true
  try {
    const [departmentItems, titleItems, majorItems] = await Promise.all([
      api.get('/catalog/DEPARTMENT'),
      api.get('/catalog/TITLE'),
      api.get('/catalog/MAJOR')
    ])
    departments.value = Array.isArray(departmentItems) ? departmentItems : []
    titles.value = Array.isArray(titleItems) ? titleItems : []
    majors.value = Array.isArray(majorItems) ? majorItems : []
    registrationCatalogsLoaded.value = true
  } catch (error) {
    notifyError(error)
  } finally {
    registrationCatalogsLoading.value = false
  }
}

function selectRegistrationRole(roleCode) {
  form.roleCode = roleCode
  if (roleCode === 'student') form.title = ''
  else {
    form.majorId = ''
    form.classId = ''
    classes.value = []
    form.className = ''
  }
}

function selectRegistrationDepartment(event) {
  const department = departments.value[Number(event.detail.value)]
  form.department = department?.name || ''
  form.departmentId = department?.id || ''
  form.majorId = ''
  form.classId = ''
  classes.value = []
}

async function selectRegistrationMajor(event) {
  form.majorId = availableMajors.value[Number(event.detail.value)]?.id || ''
  form.classId = ''
  classes.value = []
  if (!form.majorId) return
  try {
    const items = await api.get(`/catalog/CLASS?majorId=${encodeURIComponent(form.majorId)}`)
    classes.value = Array.isArray(items) ? items : []
  } catch (error) {
    notifyError(error)
  }
}

function selectRegistrationClass(event) {
  form.classId = classes.value[Number(event.detail.value)]?.id || ''
}

function selectRegistrationTitle(event) {
  form.title = titles.value[Number(event.detail.value)]?.name || ''
}

const availableMajors = computed(() => majors.value.filter(item =>
  item.departmentId === form.departmentId && item.status === 1
))
const selectedMajor = computed(() => availableMajors.value.find(item => item.id === form.majorId))
const selectedClass = computed(() => classes.value.find(item => item.id === form.classId))

async function submitAccount(register = false) {
  if (busy.value) return
  busy.value = true
  try {
    const body = {
      account: form.account.trim(),
      password: form.password,
      captchaKey: captcha.captchaKey,
      captchaCode: form.captchaCode.trim()
    }
    if (register) {
      body.roleCode = form.roleCode
      body.department = form.department
      body.departmentId = form.departmentId
      body.title = form.roleCode === 'teacher' ? form.title : ''
      body.majorId = form.roleCode === 'student' ? form.majorId : ''
      body.classId = form.roleCode === 'student' ? form.classId : ''
      body.className = ''
      await api.post('/user/register', body)
      mode.value = 'account'
      form.department = ''
      form.departmentId = ''
      form.majorId = ''
      form.classId = ''
      classes.value = []
      form.title = ''
      form.className = ''
      uni.showToast({ title: '账号已创建，请登录', icon: 'none' })
      await refreshCaptcha()
      return
    }
    enter(await api.post('/auth/login', body), false)
  } catch (error) {
    notifyError(error)
    await refreshCaptcha()
  } finally {
    busy.value = false
  }
}

// #ifdef MP-WEIXIN
async function submitWechat() {
  if (busy.value) return
  busy.value = true
  try {
    const login = await uni.login({ provider: 'weixin' })
    if (!login.code) throw new Error('暂时无法获取微信授权码')
    const result = await api.post('/auth/wechat/login', {
      code: login.code,
      captchaKey: captcha.captchaKey,
      captchaCode: form.captchaCode.trim()
    })
    enter(result, true)
  } catch (error) {
    notifyError(error)
    await refreshCaptcha()
  } finally {
    busy.value = false
  }
}
// #endif

function enter(result, wechatBound) {
  uni.setStorageSync('tokenName', result.tokenName)
  uni.setStorageSync('tokenValue', result.tokenValue)
  uni.setStorageSync('currentUser', result.user)
  uni.setStorageSync('wechatBound', wechatBound)
  uni.switchTab({ url: '/pages/home/index' })
}
</script>

<template>
  <view class="login-shell">
    <view class="brand">
      <view class="brand-mark"><view /><view /><view /></view>
      <text class="brand-name">知序</text>
      <text class="brand-caption">CLASSCORE · LEARNING SPACE</text>
    </view>
    <view class="hero-copy">
      <text class="eyebrow">A QUIETER WAY TO LEARN</text>
      <text class="hero-title">让每一次学习，<text>都有迹可循。</text></text>
      <text class="hero-subtitle">课程、练习与成长，都在一个清晰的空间。</text>
    </view>

    <view class="login-card surface">
      <view class="mode-tabs">
        <!-- #ifdef MP-WEIXIN -->
        <text :class="{ active: mode === 'wechat' }" @tap="mode = 'wechat'">微信登录</text>
        <!-- #endif -->
        <text :class="{ active: mode === 'account' }" @tap="changeMode('account')">账号登录</text>
        <text :class="{ active: mode === 'register' }" @tap="changeMode('register')">创建账号</text>
      </view>

      <text class="card-title">{{ mode === 'wechat' ? '微信继续' : mode === 'register' ? '创建你的账号' : '欢迎回来' }}</text>
      <text class="card-subtitle">用一个账号，连接你的全部课程</text>
      <text v-if="mode === 'register'" class="registration-role-hint">选择注册身份后，系统将按对应角色开放功能。管理员账号仅由现有管理员管理，不能公开注册。</text>

      <template v-if="mode !== 'wechat'">
        <text class="field-label">账号</text>
        <input v-model="form.account" class="form-input" placeholder="请输入账号" maxlength="100" />
        <text class="field-label">密码</text>
        <input v-model="form.password" class="form-input" password placeholder="至少 8 位" maxlength="72" />
        <view v-if="mode === 'register'" class="registration-role-picker">
          <text class="field-label">注册身份</text>
          <view class="registration-role-options">
            <view
              v-for="role in registrationRoles"
              :key="role.code"
              class="registration-role-option"
              :class="{ selected: form.roleCode === role.code }"
              @tap="selectRegistrationRole(role.code)"
            >
              <text class="registration-role-name">{{ role.label }}</text>
              <text class="registration-role-description">{{ role.description }}</text>
            </view>
          </view>
          <text class="field-label">学院（选填）</text>
          <picker :range="departments" range-key="name" @change="selectRegistrationDepartment">
            <view class="form-input picker-value">{{ form.department || (registrationCatalogsLoading ? '正在加载学院…' : '从目录选择学院') }}⌄</view>
          </picker>
          <template v-if="form.roleCode === 'teacher'">
            <text class="field-label">职称（选填）</text>
            <picker :range="titles" range-key="name" @change="selectRegistrationTitle">
              <view class="form-input picker-value">{{ form.title || (registrationCatalogsLoading ? '正在加载职称…' : '从目录选择职称') }}⌄</view>
            </picker>
          </template>
          <template v-else>
            <text class="field-label">专业（选填）</text>
            <picker
              v-if="form.departmentId"
              :range="availableMajors"
              range-key="name"
              @change="selectRegistrationMajor"
            >
              <view class="form-input picker-value">{{ selectedMajor?.name || '选择本学院专业' }}⌄</view>
            </picker>
            <view v-else class="form-input picker-value muted">请先选择学院</view>
            <text class="field-label">班级（选填）</text>
            <picker
              v-if="form.majorId"
              :range="classes"
              range-key="classNumber"
              @change="selectRegistrationClass"
            >
              <view class="form-input picker-value">{{ selectedClass ? `${selectedClass.classNumber}班` : (classes.length ? '选择本专业班级' : '该专业暂无可选班级') }}⌄</view>
            </picker>
            <view v-else class="form-input picker-value muted">请先选择专业</view>
          </template>
        </view>
      </template>

      <text v-else class="wechat-hint">使用已绑定的微信账号进入学习空间</text>
      <view class="captcha-row">
        <input v-model="form.captchaCode" class="form-input captcha-field" placeholder="输入图形验证码" maxlength="8" />
        <image class="captcha-image" :src="captcha.captchaImg" mode="aspectFill" @tap="refreshCaptcha" />
      </view>

      <button v-if="mode === 'wechat'" class="primary-button wechat-button" :loading="busy" :disabled="busy" @tap="submitWechat">
        <text class="wechat-glyph">W</text> 使用微信登录
      </button>
      <button v-else class="primary-button" :loading="busy" :disabled="busy" @tap="submitAccount(mode === 'register')">
        {{ mode === 'register' ? '创建账号' : '登录' }}
      </button>
      <text class="hint" @tap="refreshCaptcha">验证码看不清？轻触图片刷新</text>
      <!-- #ifdef MP-WEIXIN -->
      <text v-if="mode === 'wechat'" class="hint">首次使用微信，请先账号登录后绑定</text>
      <!-- #endif -->
    </view>
    <view class="login-footer"><text>一堂课，一点进步。</text><text>微信小程序 · H5 · iOS · Android</text></view>
  </view>
</template>

<style lang="scss" scoped>
.login-shell {
  min-height: 100vh;
  padding: 46rpx 34rpx 50rpx;
  box-sizing: border-box;
  background: radial-gradient(ellipse at 92% 3%, rgba(201, 111, 76, .15), transparent 34%), var(--paper);
}
.brand { display: flex; align-items: center; position: relative; height: 66rpx; }
.brand-mark { display: flex; align-items: flex-end; gap: 5rpx; width: 40rpx; height: 36rpx; margin-right: 12rpx; }
.brand-mark view { width: 8rpx; border-radius: 8rpx; background: var(--clay); }
.brand-mark view:nth-child(1) { height: 17rpx; }
.brand-mark view:nth-child(2) { height: 28rpx; background: var(--forest); }
.brand-mark view:nth-child(3) { height: 23rpx; background: #87907e; }
.brand-name { color: var(--forest); font: 700 34rpx Georgia, serif; letter-spacing: 2rpx; }
.brand-caption { position: absolute; right: 0; color: #97988f; font-size: 15rpx; letter-spacing: 2rpx; }
.hero-copy { display: flex; flex-direction: column; margin: 84rpx 0 42rpx; }
.hero-title { margin-top: 21rpx; color: var(--ink); font: 500 46rpx/1.45 Georgia, serif; }
.hero-title text { color: var(--clay); }
.hero-subtitle { margin-top: 17rpx; color: #777b74; font-size: 23rpx; }
.login-card { padding: 10rpx 28rpx 32rpx; }
.mode-tabs { display: flex; justify-content: space-between; padding: 20rpx 0 24rpx; border-bottom: 1rpx solid #ecebe4; }
.mode-tabs text { position: relative; padding: 8rpx 2rpx; color: #999b93; font-size: 22rpx; }
.mode-tabs .active { color: var(--forest); font-weight: 700; }
.mode-tabs .active::after { position: absolute; right: 0; bottom: -25rpx; left: 0; height: 4rpx; border-radius: 4rpx; background: var(--clay); content: ""; }
.card-title { display: block; margin-top: 30rpx; color: var(--forest); font: 500 36rpx Georgia, serif; }
.card-subtitle, .wechat-hint { display: block; margin: 10rpx 0 26rpx; color: #898c84; font-size: 21rpx; }
.registration-role-hint { display: block; margin: -12rpx 0 20rpx; color: #73806f; font-size: 18rpx; line-height: 1.5; }
.field-label { display: block; color: #6d726b; font-size: 20rpx; }
.registration-role-picker { margin-top: 22rpx; }
.registration-role-options { display: flex; gap: 12rpx; margin-top: 10rpx; }
.registration-role-option { display: flex; flex: 1; flex-direction: column; gap: 6rpx; padding: 14rpx; border: 1rpx solid #e6e5dd; border-radius: 12rpx; background: #fff; }
.registration-role-option.selected { border-color: var(--forest); background: rgba(49, 90, 70, .06); }
.registration-role-name { color: var(--forest); font-size: 21rpx; font-weight: 700; }
.registration-role-description { color: #898c84; font-size: 16rpx; line-height: 1.4; }
.captcha-row { display: flex; gap: 14rpx; align-items: center; margin: 22rpx 0; }
.captcha-field { flex: 1; min-width: 0; margin: 0; }
.captcha-image { width: 220rpx; height: 84rpx; border: 1rpx solid #e6e5dd; border-radius: 12rpx; background: white; }
.wechat-button { background: #315a46; }
.wechat-glyph { margin-right: 16rpx; color: #c7df8c; font: 700 32rpx Georgia, serif; }
.hint { display: block; margin-top: 18rpx; color: #8c8f87; font-size: 20rpx; text-align: center; }
.login-footer { display: flex; justify-content: space-between; margin-top: 34rpx; color: #a0a097; font-size: 17rpx; letter-spacing: 1rpx; }
@media screen and (min-width: 768px) {
  .login-shell { max-width: 620px; margin: 0 auto; padding-top: 8vh; }
  .hero-copy { margin-top: 80px; }
  .login-card { padding: 16px 28px 30px; }
}
</style>
