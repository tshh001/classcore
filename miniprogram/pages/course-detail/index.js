const api = require('../../utils/api')

Page({
  data: {
    course: null,
    loading: true
  },

  onLoad(options) {
    this.loadCourse(decodeURIComponent(options.courseId || ''))
  },

  async loadCourse(courseId) {
    try {
      const course = await api.get(`/courses/${encodeURIComponent(courseId)}`)
      const statusLabels = {
        PUBLISHED: '进行中',
        DRAFT: '草稿',
        PENDING_REVIEW: '审核中',
        REJECTED: '需修改'
      }
      this.setData({
        course: {
          ...course,
          statusLabel: statusLabels[course.status] || course.status || '课程空间'
        }
      })
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  }
})
