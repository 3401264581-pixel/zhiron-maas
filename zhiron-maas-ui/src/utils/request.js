import axios from 'axios'
import { Message, MessageBox } from 'element-ui'
import router from '@/router'

// 创建axios实例
const service = axios.create({
  baseURL: process.env.VUE_APP_BASE_API || '/api',
  timeout: 60000
})

// 请求拦截器 — 自动携带Token
service.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers['Authorization'] = 'Bearer ' + token
    }
    return config
  },
  error => {
    console.error('请求错误:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器 — 统一错误处理
service.interceptors.response.use(
  response => {
    const res = response.data
    if (res.code !== 200) {
      if (res.code === 401) {
        handleUnauthorized()
      } else if (res.code === 429) {
        Message.warning(res.msg || '请求过于频繁，请稍后再试')
      } else {
        Message.error(res.msg || '请求失败')
      }
      return Promise.reject(new Error(res.msg || '请求失败'))
    }
    return res
  },
  error => {
    const status = error.response ? error.response.status : 0
    if (status === 401) {
      handleUnauthorized()
    } else if (status === 429) {
      Message.warning('请求过于频繁，请稍后再试')
    } else {
      Message.error(error.message || '网络异常')
    }
    return Promise.reject(error)
  }
)

/** 401统一处理 */
let isShowingAuthDialog = false
function handleUnauthorized() {
  if (router.currentRoute.path === '/login') return
  if (isShowingAuthDialog) return
  isShowingAuthDialog = true
  MessageBox.confirm('登录已过期，请重新登录', '提示', {
    confirmButtonText: '重新登录',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    localStorage.removeItem('token')
    localStorage.removeItem('userId')
    localStorage.removeItem('username')
    localStorage.removeItem('nickName')
    router.push('/login')
  }).catch(() => {}).finally(() => {
    isShowingAuthDialog = false
  })
}

export default service
