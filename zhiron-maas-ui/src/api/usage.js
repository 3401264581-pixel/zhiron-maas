import request from '@/utils/request'

// 获取用量统计
export function getUsageStats() {
  return request({
    url: '/usage/stats',
    method: 'get'
  })
}

// 获取调用记录
export function getUsageRecords() {
  return request({
    url: '/usage/records',
    method: 'get'
  })
}
