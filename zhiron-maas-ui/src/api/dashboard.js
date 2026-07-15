import request from '@/utils/request'

export function getOverview() {
  return request({ url: '/dashboard/overview', method: 'get' })
}

export function getTrend() {
  return request({ url: '/dashboard/trend', method: 'get' })
}
