<script setup>
import { onShow } from '@dcloudio/uni-app'
import { reactive, ref } from 'vue'
import { api } from '../services/api'
import { isAdmin, notifyError, requireSession, storeCurrentUser } from '../services/format'
import { pagedUrl, usePagedList } from '../services/pagination'

const userPage = usePagedList()
const users = userPage.items
const hasMoreUsers = userPage.hasMore
const loadingUsers = userPage.loading
const userTotal = userPage.total
const roles = ref([])
const permissions = ref([])
const selectedRoleId = ref('')
const selectedPermissions = ref([])
const activeTab = ref('users')
const keyword = ref('')
const creating = ref(false)
const form = reactive({ account: '', name: '', initialPassword: '', roles: [] })
const busy = ref(false)
const editingUserId = ref('')
const editForm = reactive({ name: '', title: '', contact: '' })

onShow(load)

async function load(reset = true) {
  if (!requireSession()) return
  if (!isAdmin()) {
    uni.showToast({ title: '当前账号没有管理权限', icon: 'none' })
    uni.navigateBack()
    return
  }
  try {
    const [_, roleList] = await Promise.all([
      userPage.load((pageNum, pageSize) => api.get(pagedUrl('/admin/users', pageNum, pageSize, {
        account: keyword.value.trim()
      })), reset),
      roles.value.length ? Promise.resolve(roles.value) : api.get('/admin/roles')
    ])
    roles.value = Array.isArray(roleList) ? roleList : []
    if (!selectedRoleId.value && roles.value.length) selectedRoleId.value = roles.value[0].id
    if (activeTab.value === 'permissions') await loadRolePermissions()
  } catch (error) { notifyError(error) }
}

async function switchTab(tab) {
  activeTab.value = tab
  if (tab === 'permissions') await loadRolePermissions()
}

async function loadRolePermissions() {
  if (!roles.value.length) {
    try { roles.value = await api.get('/admin/roles') }
    catch (error) { notifyError(error); return }
  }
  if (!permissions.value.length) {
    try { permissions.value = await api.get('/admin/permissions') }
    catch (error) { notifyError(error); return }
  }
  if (!selectedRoleId.value && roles.value.length) selectedRoleId.value = roles.value[0].id
  if (!selectedRoleId.value) return
  try { selectedPermissions.value = await api.get(`/admin/roles/${encodeURIComponent(selectedRoleId.value)}/permissions`) }
  catch (error) { notifyError(error) }
}

async function changeRole(roleId) {
  selectedRoleId.value = roleId
  await loadRolePermissions()
}

function togglePermission(permissionId) {
  selectedPermissions.value = selectedPermissions.value.includes(permissionId)
    ? selectedPermissions.value.filter(id => id !== permissionId)
    : [...selectedPermissions.value, permissionId]
}

async function savePermissions() {
  try {
    await api.put(`/admin/roles/${encodeURIComponent(selectedRoleId.value)}/permissions`, {
      permissionIds: selectedPermissions.value
    })
    uni.showToast({ title: '角色权限已更新', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function toggleStatus(user) {
  const status = user.status === 1 ? 0 : 1
  try {
    await api.put(`/admin/users/${encodeURIComponent(user.id)}/status`, { status })
    user.status = status
    uni.showToast({ title: status === 1 ? '账号已启用' : '账号已停用', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function toggleRole(user, role) {
  const currentRoleIds = roles.value.filter(item => user.roles?.includes(item.code)).map(item => item.id)
  if (currentRoleIds.length === 1 && currentRoleIds[0] === role.id) {
    uni.showToast({ title: '账号至少需要保留一个角色', icon: 'none' })
    return
  }
  const roleIds = currentRoleIds.includes(role.id)
    ? currentRoleIds.filter(id => id !== role.id)
    : [...currentRoleIds, role.id]
  try {
    await api.put(`/admin/users/${encodeURIComponent(user.id)}/roles`, { roleIds })
    user.roles = roles.value.filter(item => roleIds.includes(item.id)).map(item => item.code)
    const currentUser = uni.getStorageSync('currentUser') || {}
    if (currentUser.id === user.id) {
      const identity = await api.get('/auth/me')
      storeCurrentUser({ ...identity.user, permissions: identity.permissions || [] })
    }
  } catch (error) { notifyError(error) }
}

async function createUser() {
  if (!form.account.trim() || !form.name.trim() || form.initialPassword.length < 8) {
    return uni.showToast({ title: '账号、姓名必填，初始密码至少 8 位', icon: 'none' })
  }
  busy.value = true
  try {
    await api.post('/admin/users', {
      account: form.account.trim(),
      name: form.name.trim(),
      initialPassword: form.initialPassword,
      roles: form.roles.map(id => roles.value.find(item => item.id === id)?.code).filter(Boolean)
    })
    Object.assign(form, { account: '', name: '', initialPassword: '', roles: [] })
    creating.value = false
    await load()
  } catch (error) { notifyError(error) }
  finally { busy.value = false }
}

function startEditUser(user) {
  editingUserId.value = user.id
  Object.assign(editForm, {
    name: user.name || '',
    title: user.title || '',
    contact: user.contact || ''
  })
}

function cancelEditUser() {
  editingUserId.value = ''
  Object.assign(editForm, { name: '', title: '', contact: '' })
}

async function saveUserEdit(user) {
  if (!editForm.name.trim()) return uni.showToast({ title: '姓名不能为空', icon: 'none' })
  busy.value = true
  try {
    await api.put(`/admin/users/${encodeURIComponent(user.id)}`, {
      name: editForm.name.trim(),
      title: editForm.title.trim(),
      contact: editForm.contact.trim(),
      department: user.department || null,
      className: user.className || null
    })
    user.name = editForm.name.trim()
    user.title = editForm.title.trim() || null
    user.contact = editForm.contact.trim() || null
    cancelEditUser()
    uni.showToast({ title: '账号资料已更新', icon: 'success' })
  } catch (error) { notifyError(error) }
  finally { busy.value = false }
}

async function resetUserPassword(user) {
  const response = await new Promise(resolve => uni.showModal({
    title: '重置密码',
    content: `为 ${user.name || user.account} 设置新密码`,
    editable: true,
    placeholderText: '至少 8 位新密码',
    success: resolve,
    fail: () => resolve({ confirm: false })
  }))
  if (!response.confirm) return
  const newPassword = String(response.content || '')
  if (newPassword.length < 8) return uni.showToast({ title: '新密码至少 8 位', icon: 'none' })
  try {
    await api.post(`/admin/users/${encodeURIComponent(user.id)}/password-reset`, { newPassword })
    uni.showToast({ title: '密码已重置，用户需重新登录', icon: 'success' })
  } catch (error) { notifyError(error) }
}

function toggleCreateForm() {
  creating.value = !creating.value
  if (creating.value && !form.roles.length) {
    const student = roles.value.find(role => role.code === 'student')
    if (student) form.roles = [student.id]
  }
}

function toggleCreateRole(role) {
  if (form.roles.length === 1 && form.roles[0] === role.id) {
    uni.showToast({ title: '新账号至少需要一个角色', icon: 'none' })
    return
  }
  form.roles = form.roles.includes(role.id)
    ? form.roles.filter(id => id !== role.id)
    : [...form.roles, role.id]
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell users-page">
    <view class="eyebrow">ACCOUNT & ACCESS</view>
    <text class="display-title">每个账号，都有位置。</text>
    <view class="row-between action-row">
      <input v-model="keyword" data-testid="admin-user-search" class="form-input search-input" placeholder="搜索账号" confirm-type="search" @confirm="load" />
      <button data-testid="admin-user-search-submit" class="secondary-button search-button" @tap="load">搜索</button>
    </view>
    <view class="tabs">
      <text data-testid="admin-users-tab" :class="{ active: activeTab === 'users' }" @tap="switchTab('users')">用户管理</text>
      <text data-testid="admin-permissions-tab" :class="{ active: activeTab === 'permissions' }" @tap="switchTab('permissions')">角色权限</text>
    </view>
    <template v-if="activeTab === 'users'">
    <button data-testid="admin-user-create-toggle" class="primary-button create-toggle" @tap="toggleCreateForm">＋ 创建用户</button>
    <view v-if="creating" class="surface create-card">
      <text class="form-title">新增账号</text>
      <input v-model="form.account" data-testid="admin-user-new-account" class="form-input" placeholder="登录账号" maxlength="100" />
      <input v-model="form.name" data-testid="admin-user-new-name" class="form-input" placeholder="用户姓名" maxlength="100" />
      <input v-model="form.initialPassword" data-testid="admin-user-new-password" class="form-input" password placeholder="初始密码（至少 8 位）" maxlength="72" />
      <view class="role-options"><text v-for="role in roles" :key="role.id" :data-testid="`admin-user-create-role-${role.code}`" :class="['role-chip', { selected: form.roles.includes(role.id) }]" @tap="toggleCreateRole(role)">{{ role.name }}</text></view>
      <button data-testid="admin-user-create-submit" class="primary-button" :loading="busy" @tap="createUser">创建账号</button>
    </view>
    <view class="row-between list-summary"><text>用户</text><text>{{ users.length }} / {{ userTotal }}</text></view>
    <view v-for="user in users" :key="user.id" data-testid="admin-user-card" class="surface user-card">
      <view class="row-between"><view><text class="user-name">{{ user.name }}</text><text class="account">{{ user.account }}</text></view>
        <text :class="['status', { disabled: user.status !== 1 }]">{{ user.status === 1 ? '正常' : '已停用' }}</text>
      </view>
      <view class="role-options">
        <text v-for="role in roles" :key="role.id" :data-testid="`admin-user-role-${role.code}`" :class="['role-chip', { selected: user.roles?.includes(role.code) }]" @tap="toggleRole(user, role)">{{ role.name }}</text>
      </view>
      <view class="row-between user-bottom"><text class="muted">{{ [user.department, user.title, user.className, user.contact].filter(Boolean).join(' · ') || '未填写组织信息' }}</text><view class="user-actions"><text data-testid="admin-user-edit-open" class="text-action" @tap="startEditUser(user)">编辑资料</text><text data-testid="admin-user-password-reset" class="text-action" @tap="resetUserPassword(user)">重置密码</text><text data-testid="admin-user-status-toggle" class="text-action" @tap="toggleStatus(user)">{{ user.status === 1 ? '停用账号' : '启用账号' }}</text></view></view>
      <view v-if="editingUserId === user.id" class="edit-user-card">
        <input v-model="editForm.name" data-testid="admin-user-edit-name" class="form-input" placeholder="姓名" maxlength="100" />
        <input v-model="editForm.title" data-testid="admin-user-edit-title" class="form-input" placeholder="职称（可选）" maxlength="100" />
        <input v-model="editForm.contact" data-testid="admin-user-edit-contact" class="form-input" placeholder="联系方式（可选）" maxlength="255" />
        <view class="row-between edit-actions">
          <button class="secondary-button" @tap="cancelEditUser">取消</button>
          <button data-testid="admin-user-edit-save" class="primary-button" :loading="busy" @tap="saveUserEdit(user)">保存资料</button>
        </view>
      </view>
    </view>
    <view v-if="!users.length" class="surface empty">没有匹配的用户。</view>
    <view class="pagination-control">
      <button v-if="hasMoreUsers" class="secondary-button" :loading="loadingUsers" @tap="load(false)">加载更多用户</button>
      <text v-else>已显示 {{ users.length }} / {{ userTotal }} 位用户</text>
    </view>
    </template>
    <template v-else>
      <picker :range="roles" range-key="name" :value="Math.max(0, roles.findIndex(role => role.id === selectedRoleId))" @change="changeRole(roles[Number($event.detail.value)]?.id)">
        <view data-testid="admin-role-picker" class="surface role-picker">为角色配置权限：{{ roles.find(role => role.id === selectedRoleId)?.name || '选择角色' }}⌄</view>
      </picker>
      <view class="permission-list">
        <view v-for="permission in permissions" :key="permission.id" :data-testid="`admin-permission-${permission.code}`" :class="['surface', 'permission-row', { selected: selectedPermissions.includes(permission.id) }]" @tap="togglePermission(permission.id)">
          <view><text class="permission-name">{{ permission.name }}</text><text class="permission-code">{{ permission.code }}</text></view>
          <text class="permission-check">{{ selectedPermissions.includes(permission.id) ? '✓' : '+' }}</text>
        </view>
      </view>
      <button data-testid="admin-permissions-save" class="primary-button save-permissions" @tap="savePermissions">保存角色权限</button>
    </template>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.users-page { padding-top: 42rpx; padding-bottom: 40rpx; }
.action-row { gap: 10rpx; align-items: center; }
.search-input { flex: 1; margin: 12rpx 0; }
.search-button { width: 125rpx; min-height: 70rpx; flex: 0 0 125rpx; padding: 0; font-size: 18rpx; }
.create-toggle { margin: 8rpx 0 16rpx; }
.create-card, .user-card { margin-bottom: 12rpx; padding: 18rpx; }
.form-title { display: block; margin-bottom: 11rpx; color: var(--brand); font-size: 23rpx; font-weight: 600; }
.role-options { display: flex; flex-wrap: wrap; gap: 9rpx; margin: 14rpx 0; }
.role-chip { padding: 9rpx 14rpx; border: 1rpx solid #d8dde2; border-radius: 30rpx; color: #818589; font-size: 17rpx; }
.role-chip.selected { border-color: #98a2ab; background: #e9edf1; color: #525e69; }
.user-name { display: block; color: #353b41; font-size: 22rpx; font-weight: 600; }
.account { display: block; margin-top: 5rpx; color: #93979b; font-size: 17rpx; }
.status { color: #647380; font-size: 17rpx; }
.status.disabled { color: #63809b; }
.user-bottom { border-top: 1rpx solid #e8ecef; padding-top: 12rpx; }
.muted { color: #92969a; font-size: 17rpx; }
.text-action { color: #5c7891; font-size: 18rpx; }
.user-actions { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 14rpx; }
.edit-user-card { margin-top: 14rpx; padding-top: 14rpx; border-top: 1rpx solid #e8ecef; }
.edit-user-card .form-input { margin-bottom: 10rpx; }
.edit-actions { gap: 12rpx; margin-top: 10rpx; }
.edit-actions button { min-height: 62rpx; margin: 0; font-size: 18rpx; }
.empty { padding: 35rpx; color: #8d9195; text-align: center; }
.tabs { display: flex; gap: 25rpx; margin: 14rpx 0; border-bottom: 1rpx solid #dce2e8; }
.tabs text { padding: 12rpx 1rpx; color: #93979b; font-size: 19rpx; }
.tabs .active { border-bottom: 4rpx solid var(--secondary); color: var(--brand); font-weight: 600; }
.role-picker { margin: 14rpx 0; padding: 18rpx; color: #606467; font-size: 20rpx; }
.permission-list { display: flex; flex-direction: column; gap: 9rpx; }
.permission-row { display: flex; align-items: center; justify-content: space-between; padding: 14rpx; }
.permission-row.selected { border-color: #98a2ab; background: #ebeff3; }
.permission-name, .permission-code { display: block; }
.permission-name { color: #42484d; font-size: 19rpx; }
.permission-code { margin-top: 5rpx; color: #94989c; font-size: 15rpx; }
.permission-check { color: var(--secondary); font-size: 23rpx; }
.save-permissions { margin-top: 17rpx; }
</style>
