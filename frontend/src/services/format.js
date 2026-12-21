import { ref } from 'vue'

const currentUser = ref(null)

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

export function storeCurrentUser(user) {
  const value = user || {}
  currentUser.value = value
  uni.setStorageSync('currentUser', value)
  uni.$emit('current-user-updated', value)
}

function storedUser() {
  if (currentUser.value === null) {
    currentUser.value = uni.getStorageSync('currentUser') || {}
  }
  return currentUser.value
}

export function userRoles() {
  const user = storedUser()
  return Array.isArray(user.roles) ? user.roles : []
}

export function isTeacherOrAdmin() {
  const roles = userRoles()
  return roles.includes('admin')
    || (roles.includes('teacher') && hasPermission('course.create'))
}

export function isAdmin() {
  return userRoles().includes('admin')
}

export function hasPermission(permissionCode) {
  const user = storedUser()
  return userRoles().includes('admin')
    || (Array.isArray(user.permissions) && user.permissions.includes(permissionCode))
}

export function canManageCourse(course, permissionCode = 'course.manage') {
  const user = storedUser()
  const roles = userRoles()
  return roles.includes('admin')
    || (roles.includes('teacher') && course?.teacherId === user.id && hasPermission(permissionCode))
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
