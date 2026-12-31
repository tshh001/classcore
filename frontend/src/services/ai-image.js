const IMAGE_TYPES = {
  avif: 'image/avif',
  bmp: 'image/bmp',
  gif: 'image/gif',
  jpeg: 'image/jpeg',
  jpg: 'image/jpeg',
  png: 'image/png',
  webp: 'image/webp'
}

function imageMimeType(file, path) {
  if (file?.type?.startsWith('image/')) return file.type
  const name = file?.name || path || ''
  const extension = name.match(/\.([a-z0-9]+)(?:[?#].*)?$/i)?.[1]?.toLowerCase()
  const mimeType = IMAGE_TYPES[extension]
  if (!mimeType) throw new Error('无法识别图片格式，请重新选择图片')
  return mimeType
}

function readAsDataUrl(file, path, mimeType) {
  if (typeof FileReader !== 'undefined') {
    return new Promise((resolve, reject) => {
      const reader = new FileReader()
      reader.onload = () => resolve(String(reader.result))
      reader.onerror = reject
      const source = file?.file || (typeof Blob !== 'undefined' && file instanceof Blob ? file : null)
      if (source) {
        reader.readAsDataURL(source)
      } else if (path) {
        fetch(path)
          .then(response => {
            if (!response.ok) throw new Error('图片读取失败，请重新选择图片')
            return response.blob()
          })
          .then(blob => reader.readAsDataURL(blob))
          .catch(reject)
      } else {
        reject(new Error('图片读取失败，请重新选择图片'))
      }
    })
  }

  return new Promise((resolve, reject) => {
    const fileSystem = uni.getFileSystemManager?.()
    if (!fileSystem) return reject(new Error('当前平台不支持读取图片'))
    fileSystem.readFile({
      filePath: path,
      encoding: 'base64',
      success: result => resolve(`data:${mimeType};base64,${result.data}`),
      fail: reject
    })
  })
}

export async function chooseAiImage() {
  const selected = await new Promise((resolve, reject) => uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],
    success: resolve,
    fail: reject
  }))
  const file = selected.tempFiles?.[0]
  const path = selected.tempFilePaths?.[0]
  const mimeType = imageMimeType(file, path)
  const dataUrl = await readAsDataUrl(file, path, mimeType)
  const match = dataUrl.match(/^data:(image\/[^;]+);base64,(.+)$/)
  if (!match) throw new Error('图片读取失败，请重新选择图片')
  return {
    mimeType: match[1],
    base64: match[2],
    previewUrl: path || dataUrl
  }
}
