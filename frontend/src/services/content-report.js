import { api } from './api'
import { notifyError } from './format'

export async function reportContent(targetType, targetId) {
  const result = await new Promise(resolve => uni.showModal({
    title: '举报内容',
    editable: true,
    placeholderText: '请填写举报原因',
    success: resolve,
    fail: () => resolve({ confirm: false })
  }))
  if (!result.confirm) return

  const reason = String(result.content || '').trim()
  if (!reason) {
    uni.showToast({ title: '请填写举报原因', icon: 'none' })
    return
  }
  if (reason.length > 2000) {
    uni.showToast({ title: '举报原因不能超过 2000 个字符', icon: 'none' })
    return
  }

  try {
    await api.post('/content-reports', { targetType, targetId, reason })
    uni.showToast({ title: '举报已提交，管理员将进行审核', icon: 'success' })
  } catch (error) {
    notifyError(error)
  }
}
