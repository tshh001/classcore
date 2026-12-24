const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://127.0.0.1:8085/core'
export const AI_REQUEST_TIMEOUT = 420000

function getHeader(json = true) {
  const header = json ? { 'content-type': 'application/json' } : {}
  const tokenName = uni.getStorageSync('tokenName')
  const tokenValue = uni.getStorageSync('tokenValue')
  if (tokenName && tokenValue) header[tokenName] = tokenValue
  return header
}

function clearSession() {
  uni.removeStorageSync('tokenName')
  uni.removeStorageSync('tokenValue')
  uni.removeStorageSync('currentUser')
  uni.removeStorageSync('wechatBound')
  uni.$emit('session-expired')
}

function isUnauthorized(statusCode, body) {
  const code = Number(body?.code)
  return statusCode === 401 || code === 401 || code === 1002 || code === 1102
}

export function request(path, method = 'GET', data, timeout = 20000) {
  return new Promise((resolve, reject) => {
    uni.request({
      url: `${API_BASE_URL}${path}`,
      method,
      data,
      header: getHeader(),
      timeout,
      success(response) {
        const body = response.data || {}
        if (isUnauthorized(response.statusCode, body)) {
          clearSession()
          reject(new Error('登录已过期，请重新登录'))
          return
        }
        if (response.statusCode < 200 || response.statusCode >= 300 || body.code !== 200) {
          reject(new Error(body.msg || '请求未完成，请稍后重试'))
          return
        }
        resolve(body.data)
      },
      fail(error) {
        reject(new Error(error.errMsg || '无法连接服务，请检查网络和 API 地址'))
      }
    })
  })
}

export function upload(path, filePath, formData = {}) {
  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: `${API_BASE_URL}${path}`,
      filePath,
      name: 'file',
      formData,
      header: getHeader(false),
      timeout: 60000,
      success(response) {
        let body
        try {
          body = JSON.parse(response.data || '{}')
        } catch {
          reject(new Error('服务返回了无法识别的上传结果'))
          return
        }
        if (isUnauthorized(response.statusCode, body)) {
          clearSession()
          reject(new Error('登录已过期，请重新登录'))
          return
        }
        if (response.statusCode < 200 || response.statusCode >= 300 || body.code !== 200) {
          reject(new Error(body.msg || '上传未完成'))
          return
        }
        resolve(body.data)
      },
      fail(error) {
        reject(new Error(error.errMsg || '文件上传失败'))
      }
    })
  })
}

export function download(path, fileName) {
  return new Promise((resolve, reject) => {
    uni.downloadFile({
      url: `${API_BASE_URL}${path}`,
      header: getHeader(false),
      success(response) {
        const contentType = response.header?.['content-type'] || response.header?.['Content-Type'] || ''
        if (response.statusCode === 401) {
          clearSession()
          reject(new Error('登录已过期，请重新登录'))
          return
        }
        if (contentType.includes('application/json')) {
          reject(new Error('服务未返回可下载文件，请检查登录状态和资料权限'))
          return
        }
        if (response.statusCode === 403) {
          reject(new Error('当前账号没有下载权限'))
          return
        }
        if (response.statusCode < 200 || response.statusCode >= 300) {
          reject(new Error('文件下载失败'))
          return
        }
        // #ifdef H5
        const link = document.createElement('a')
        link.href = response.tempFilePath
        link.download = fileName || '课程资料'
        link.click()
        resolve()
        // #endif
        // #ifndef H5
        uni.saveFile({
          tempFilePath: response.tempFilePath,
          success: result => resolve(result.savedFilePath),
          fail: reject
        })
        // #endif
      },
      fail(error) {
        reject(new Error(error.errMsg || '文件下载失败'))
      }
    })
  })
}

export function preview(path, contentType) {
  return new Promise((resolve, reject) => {
    uni.downloadFile({
      url: `${API_BASE_URL}${path}`,
      header: getHeader(false),
      success(response) {
        if (response.statusCode === 401) {
          clearSession()
          reject(new Error('登录已过期，请重新登录'))
          return
        }
        if (response.statusCode === 403) {
          reject(new Error('当前账号没有预览权限'))
          return
        }
        if (response.statusCode === 415) {
          reject(new Error('该资料格式暂不支持在线预览'))
          return
        }
        if (response.statusCode < 200 || response.statusCode >= 300) {
          reject(new Error('资料预览失败'))
          return
        }
        const type = String(contentType || '').split(';', 1)[0].trim().toLowerCase()
        if (type.startsWith('image/')) {
          uni.previewImage({
            urls: [response.tempFilePath],
            current: response.tempFilePath,
            success: resolve,
            fail: reject
          })
          return
        }
        uni.openDocument({
          filePath: response.tempFilePath,
          fileType: 'pdf',
          showMenu: false,
          success: resolve,
          fail: reject
        })
      },
      fail(error) {
        reject(new Error(error.errMsg || '资料预览失败'))
      }
    })
  })
}

export const api = {
  get: path => request(path),
  post: (path, body = {}, timeout) => request(path, 'POST', body, timeout),
  put: (path, body = {}) => request(path, 'PUT', body),
  delete: path => request(path, 'DELETE')
}

export { API_BASE_URL, clearSession }
