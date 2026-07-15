import request from '@/utils/request'

// 查询模型列表
export function listModel(query) {
  return request({
    url: '/ai/model/list',
    method: 'get',
    params: query
  })
}

// 新增模型
export function addModel(data) {
  return request({
    url: '/ai/model/add',
    method: 'post',
    data: data
  })
}

// 更新模型
export function updateModel(data) {
  return request({
    url: '/ai/model/update',
    method: 'put',
    data: data
  })
}

// 删除模型
export function deleteModel(id) {
  return request({
    url: '/ai/model/delete/' + id,
    method: 'delete'
  })
}

// 启停模型
export function changeModelStatus(id, status) {
  return request({
    url: '/ai/model/status/' + id + '/' + status,
    method: 'put'
  })
}
