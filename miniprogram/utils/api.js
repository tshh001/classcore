function request(path, method, data) {
  const app = getApp()
  const tokenName = wx.getStorageSync('tokenName')
  const tokenValue = wx.getStorageSync('tokenValue')
  const header = { 'content-type': 'application/json' }
  if (tokenName && tokenValue) header[tokenName] = tokenValue

  return new Promise((resolve, reject) => {
    wx.request({
      url: `${app.globalData.apiBaseUrl}${path}`,
      method: method || 'GET',
      data,
      header,
      timeout: 15000,
      success(response) {
        const body = response.data || {}
        if (response.statusCode < 200 || response.statusCode >= 300 || body.code !== 200) {
          const error = new Error(body.msg || '服务暂时不可用，请稍后重试')
          error.code = body.code || response.statusCode
          reject(error)
          return
        }
        resolve(body.data)
      },
      fail() {
        reject(new Error('无法连接服务，请检查网络和 API 地址'))
      }
    })
  })
}

module.exports = {
  get: path => request(path, 'GET'),
  post: (path, data) => request(path, 'POST', data),
  put: (path, data) => request(path, 'PUT', data)
}
