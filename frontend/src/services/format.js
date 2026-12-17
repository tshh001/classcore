export function pageData(result) {
  return result && Array.isArray(result.data) ? result.data : []
}

export function notifyError(error) {
  uni.showToast({ title: error?.message || '操作失败', icon: 'none', duration: 2800 })
}

export function requireSession() {
  if (uni.getStorageSync('tokenValue')) return true
  uni.reLaunch({ url: '/pages/login/index' })
  return false
}

export function userRoles() {
  const user = uni.getStorageSync('currentUser') || {}
  return Array.isArray(user.roles) ? user.roles : []
}

export function isTeacherOrAdmin() {
  const roles = userRoles()
  return roles.includes('admin') || roles.includes('teacher')
}

export function isAdmin() {
  return userRoles().includes('admin')
}

export function canManageCourse(course) {
  const user = uni.getStorageSync('currentUser') || {}
  const roles = userRoles()
  return roles.includes('admin')
    || (roles.includes('teacher') && course?.teacherId === user.id)
}

export function roleLabel(role) {
  return ({ student: '学生', teacher: '教师', admin: '管理员' })[role] || role
}

export function goTo(path, params = {}) {
  const query = queryString(params)
  uni.navigateTo({ url: query ? `${path}?${query}` : path })
}

export function queryString(params = {}) {
  return Object.entries(params)
    .filter(([, value]) => value !== undefined && value !== null && value !== '')
    .map(([key, value]) => `${encodeURIComponent(key)}=${encodeURIComponent(value)}`)
    .join('&')
}
