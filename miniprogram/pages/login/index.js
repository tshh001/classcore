const api = require('../../utils/api')

Page({
  data: {
    mode: 'wechat',
    account: '',
    password: '',
    captchaCode: '',
    captchaKey: '',
    captchaImg: '',
    busy: false
  },

  onLoad() {
    if (wx.getStorageSync('tokenValue')) {
      wx.switchTab({ url: '/pages/home/index' })
      return
    }
    this.refreshCaptcha()
  },

  async refreshCaptcha() {
    try {
      const captcha = await api.get('/user/captcha')
      this.setData({ captchaKey: captcha.captchaKey, captchaImg: captcha.captchaImg, captchaCode: '' })
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' })
    }
  },

  setMode(event) {
    this.setData({ mode: event.currentTarget.dataset.mode })
  },

  onInput(event) {
    this.setData({ [event.currentTarget.dataset.field]: event.detail.value })
  },

  async submitAccount() {
    if (this.data.busy) return
    this.setData({ busy: true })
    try {
      const result = await api.post('/auth/login', {
        account: this.data.account.trim(),
        password: this.data.password,
        captchaKey: this.data.captchaKey,
        captchaCode: this.data.captchaCode.trim()
      })
      this.enterApp(result, false)
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' })
      await this.refreshCaptcha()
    } finally {
      this.setData({ busy: false })
    }
  },

  async register() {
    if (this.data.busy) return
    this.setData({ busy: true })
    try {
      await api.post('/user/register', {
        account: this.data.account.trim(),
        password: this.data.password,
        captchaKey: this.data.captchaKey,
        captchaCode: this.data.captchaCode.trim()
      })
      this.setData({ mode: 'account', captchaCode: '' })
      wx.showToast({ title: '账号已创建，请登录', icon: 'none' })
      await this.refreshCaptcha()
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' })
      await this.refreshCaptcha()
    } finally {
      this.setData({ busy: false })
    }
  },

  async loginWithWechat() {
    if (this.data.busy) return
    this.setData({ busy: true })
    try {
      const loginResult = await new Promise((resolve, reject) => {
        wx.login({ success: resolve, fail: reject })
      })
      if (!loginResult.code) throw new Error('暂时无法获取微信授权码')
      const result = await api.post('/auth/wechat/login', {
        code: loginResult.code,
        captchaKey: this.data.captchaKey,
        captchaCode: this.data.captchaCode.trim()
      })
      this.enterApp(result, true)
    } catch (error) {
      const message = error.message.indexOf('尚未绑定') >= 0
        ? '微信尚未绑定，请先使用账号登录，再到「我的」完成绑定'
        : error.message
      wx.showToast({ title: message, icon: 'none', duration: 3000 })
      await this.refreshCaptcha()
    } finally {
      this.setData({ busy: false })
    }
  },

  enterApp(result, wechatBound) {
    wx.setStorageSync('tokenName', result.tokenName)
    wx.setStorageSync('tokenValue', result.tokenValue)
    wx.setStorageSync('currentUser', result.user)
    wx.setStorageSync('wechatBound', wechatBound)
    const app = getApp()
    app.startHeartbeat()
    wx.switchTab({ url: '/pages/home/index' })
  }
})
