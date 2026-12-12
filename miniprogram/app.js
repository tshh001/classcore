const api = require('./utils/api')

App({
  globalData: {
    apiBaseUrl: 'http://127.0.0.1:8085/core',
    heartbeatResult: null,
    heartbeatListeners: []
  },

  onShow() {
    if (wx.getStorageSync('tokenValue')) this.startHeartbeat()
  },

  onHide() {
    this.stopHeartbeat()
  },

  startHeartbeat() {
    this.stopHeartbeat()
    this.sendHeartbeat()
    this.heartbeatTimer = setInterval(() => this.sendHeartbeat(), 60000)
  },

  stopHeartbeat() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  },

  async sendHeartbeat() {
    if (!wx.getStorageSync('tokenValue')) return
    try {
      const result = await api.get('/heartbeat?limit=5')
      this.globalData.heartbeatResult = result
      this.globalData.heartbeatListeners.forEach(listener => listener(result))
    } catch (error) {
      if (error.code === 401) {
        this.stopHeartbeat()
        wx.removeStorageSync('tokenValue')
        wx.removeStorageSync('tokenName')
        wx.removeStorageSync('currentUser')
        wx.removeStorageSync('wechatBound')
        wx.reLaunch({ url: '/pages/login/index' })
      }
    }
  }
})
