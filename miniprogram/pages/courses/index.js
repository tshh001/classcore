const api = require('../../utils/api')

Page({
  data: {
    courses: [],
    keyword: '',
    loading: false,
    pageNum: 1,
    total: 0
  },

  onShow() {
    if (!wx.getStorageSync('tokenValue')) {
      wx.reLaunch({ url: '/pages/login/index' })
      return
    }
    this.loadCourses(true)
  },

  onPullDownRefresh() {
    this.loadCourses(true).finally(() => wx.stopPullDownRefresh())
  },

  onReachBottom() {
    if (this.data.courses.length < this.data.total && !this.data.loading) this.loadCourses(false)
  },

  onKeywordInput(event) {
    this.setData({ keyword: event.detail.value })
  },

  search() {
    this.loadCourses(true)
  },

  async loadCourses(reset) {
    if (this.data.loading) return
    const pageNum = reset ? 1 : this.data.pageNum + 1
    this.setData({ loading: true })
    try {
      const keyword = encodeURIComponent(this.data.keyword.trim())
      const page = await api.get(`/courses?pageNum=${pageNum}&pageSize=20&keyword=${keyword}`)
      const currentPage = (page.data || []).map(course => ({
        ...course,
        statusLabel: this.getStatusLabel(course.status)
      }))
      const courses = reset ? currentPage : this.data.courses.concat(currentPage)
      this.setData({ courses, pageNum, total: page.total || 0 })
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  openCourse(event) {
    wx.navigateTo({ url: `/pages/course-detail/index?courseId=${encodeURIComponent(event.currentTarget.dataset.id)}` })
  },

  getStatusLabel(status) {
    const labels = {
      PUBLISHED: '进行中',
      DRAFT: '草稿',
      PENDING_REVIEW: '审核中',
      REJECTED: '需修改'
    }
    return labels[status] || status || '课程空间'
  }
})
