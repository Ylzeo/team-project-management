import axios from 'axios'
import { ElMessage } from 'element-plus'

export const TOKEN_KEY = 'tpm_token'
export const USER_KEY = 'tpm_user'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

function toLogin() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
  const current = window.location.pathname + window.location.search
  if (!window.location.pathname.startsWith('/login')) {
    window.location.replace('/login?redirect=' + encodeURIComponent(current))
  }
}

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = 'Bearer ' + token
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data

    if (body && typeof body.code === 'number' && body.code !== 200) {
      if (body.code === 401) {
        toLogin()
      }
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body ? body.data : null
  },
  (error) => {
    const status = error.response ? error.response.status : 0
    const body = error.response ? error.response.data : null
    const message = body && body.message ? body.message : '网络异常，请稍后重试'
    if (status === 401) {
      ElMessage.error('登录状态已失效，请重新登录')
      toLogin()
    } else if (status === 403) {
      ElMessage.error(message || '没有访问权限')
    } else {
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

export default http
