import request from '@/utils/request'

export function listPlans(params) {
  return request({ url: '/ai/plan/list', method: 'get', params })
}

export function addPlan(data) {
  return request({ url: '/ai/plan/add', method: 'post', data })
}

export function updatePlan(data) {
  return request({ url: '/ai/plan/update', method: 'put', data })
}

export function deletePlan(id) {
  return request({ url: '/ai/plan/delete/' + id, method: 'delete' })
}

export function changePlanStatus(id, status) {
  return request({ url: '/ai/plan/status/' + id + '/' + status, method: 'put' })
}

export function getUserPlan(userId) {
  return request({ url: '/ai/plan/user/' + userId, method: 'get' })
}

// 用户端：获取可用套餐列表
export function getAvailablePlans() {
  return request({ url: '/ai/plan/available', method: 'get' })
}

// 用户端：订阅/升级套餐
export function subscribePlan(planId) {
  return request({ url: '/ai/plan/subscribe', method: 'post', params: { planId } })
}

// 用户端：获取当前套餐
export function getCurrentPlan() {
  return request({ url: '/ai/plan/current', method: 'get' })
}
