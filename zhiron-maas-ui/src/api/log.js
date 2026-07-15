import request from '@/utils/request'

export function listLogs(params) {
  return request({ url: '/ai/log/list', method: 'get', params })
}

export function getTodayStats() {
  return request({ url: '/ai/log/stats/today', method: 'get' })
}

export function getModelStats() {
  return request({ url: '/ai/log/stats/model', method: 'get' })
}

export function getUserTop10() {
  return request({ url: '/ai/log/stats/user', method: 'get' })
}
