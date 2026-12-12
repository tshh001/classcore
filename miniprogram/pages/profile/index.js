const api = require('../../utils/api')

Page({
  data: {
    user: {},
    initial: '知',
    bound: false,
    busy: false
  },

  onShow() {
    if (!wx.getStorageSync('tokenValue')) {
      wx.reLaunch({ url: '/pages/login/index' })
      return
    }
    const user = wx.getStorageSync('currentUser') || {}
    this.setData({
      user,
      initial: (user.name || user.account || '知').charAt(0),
      bound: wx.getStorageSync('wechatBound') === true
    })
    this.loadProfile()
  },

  async loadProfile() {
    try {
      const user = await api.get('/users/me')
      this.setData({
        user,
        initial: (user.name || user.account || '知').charAt(0)
      })
      wx.setStorageSync('currentUser', user)
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' })
    }
  },

  async bindWechat() {
    if (this.data.busy) return
    this.setData({ busy: true })
    try {
      const loginResult = await new Promise((resolve, reject) => {
        wx.login({ success: resolve, fail: reject })
      })
      if (!loginResult.code) throw new Error('暂时无法获取微信授权码')
      await api.post('/auth/wechat/bind', { code: loginResult.code })
      wx.setStorageSync('wechatBound', true)
      wx.showToast({ title: '微信绑定成功', icon: 'success' })
      this.setData({ bound: true })
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' })
    } finally {
      this.setData({ busy: false })
    }
  },

  async logout() {
    try {
      await api.post('/auth/logout', {})
    } catch (error) {
      if (error.code !== 401) wx.showToast({ title: error.message, icon: 'none' })
    }
    wx.removeStorageSync('tokenName')
    wx.removeStorageSync('tokenValue')
    wx.removeStorageSync('currentUser')
    wx.removeStorageSync('wechatBound')
    getApp().stopHeartbeat()
    wx.reLaunch({ url: '/pages/login/index' })
  }
})
