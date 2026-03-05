import { getToken } from '@/utils/auth'

const BASE_URL = 'http://localhost:9092/api'

/**
 * 上传文件（使用 uni.uploadFile，不走 request.js）
 * @param {string} filePath - 本地文件路径
 * @returns {Promise<any>} 上传成功后的数据
 */
export function uploadFile(filePath) {
  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: BASE_URL + '/file/upload',
      filePath,
      name: 'file',
      header: {
        'Authorization': 'Bearer ' + getToken()
      },
      success: (res) => {
        if (res.statusCode === 200) {
          var data
          try {
            data = JSON.parse(res.data)
          } catch (e) {
            uni.showToast({ title: '上传响应解析失败', icon: 'none' })
            reject(new Error('JSON parse error'))
            return
          }
          if (data.code === 200) {
            resolve(data.data)
          } else {
            uni.showToast({ title: data.message || '上传失败', icon: 'none' })
            reject(data)
          }
        } else {
          reject(res)
        }
      },
      fail: (err) => {
        uni.showToast({ title: '上传失败', icon: 'none' })
        reject(err)
      }
    })
  })
}
