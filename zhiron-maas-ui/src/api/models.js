import request from '@/utils/request'

// 获取模型广场列表
export function getModelSquareList() {
  return request({
    url: '/models/list',
    method: 'get'
  })
}

// 获取用户当前套餐
export function getCurrentPlan() {
  return request({
    url: '/ai/plan/current',
    method: 'get'
  })
}
