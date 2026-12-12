const api = require('../../utils/api')

Page({
  data: {
    user: {},
    pendingCount: 0,
    announcements: [],
    connectionState: '正在连接',
    greeting: '你好',
    initial: '知'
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
      greeting: this.getGreeting()
    })
    this.loadDashboard()
    const app = getApp()
    if (!this.heartbeatListener) {
      this.heartbeatListener = result => this.updateHeartbeat(result)
      app.globalData.heartbeatListeners.push(this.heartbeatListener)
    }
    if (app.globalData.heartbeatResult) this.updateHeartbeat(app.globalData.heartbeatResult)
  },

  onUnload() {
    const listeners = getApp().globalData.heartbeatListeners
    if (this.heartbeatListener) {
      getApp().globalData.heartbeatListeners = listeners.filter(listener => listener !== this.heartbeatListener)
    }
  },

  async loadDashboard() {
    try {
      const responses = await Promise.all([
        api.get('/heartbeat?limit=5'),
        api.get('/announcements?pageNum=1&pageSize=3')
      ])
      this.updateHeartbeat(responses[0])
      this.setData({ announcements: responses[1].data || [] })
    } catch (error) {
      this.setData({ connectionState: '暂时离线' })
    }
  },

  updateHeartbeat(result) {
    this.setData({
      pendingCount: (result.pendingNotifications || []).length,
      connectionState: '连接稳定'
    })
  },

  getGreeting() {
    const hour = new Date().getHours()
    if (hour < 11) return '早上好'
    if (hour < 18) return '下午好'
    return '晚上好'
  },

  openCourses() {
    wx.switchTab({ url: '/pages/courses/index' })
  },

  openProfile() {
    wx.switchTab({ url: '/pages/profile/index' })
  }
})
