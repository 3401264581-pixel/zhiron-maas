import request from '@/utils/request'

// 统一Chat调用
export function chat(data) {
  return request({
    url: '/ai/chat',
    method: 'post',
    data: data
  })
}

// 获取用户当前套餐
export function getCurrentPlan() {
  return request({
    url: '/ai/plan/current',
    method: 'get'
  })
}

// 获取模型价格配置列表
export function getModelPrices() {
  return request({
    url: '/models/list',
    method: 'get'
  })
}
