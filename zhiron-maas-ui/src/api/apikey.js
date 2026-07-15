import request from '@/utils/request'

// 生成API Key
export function generateKey(data) {
  return request({
    url: '/apikey/generate',
    method: 'post',
    data: data
  })
}

// 获取API Key列表
export function listKeys() {
  return request({
    url: '/apikey/list',
    method: 'get'
  })
}

// 删除API Key
export function deleteKey(id) {
  return request({
    url: `/apikey/${id}`,
    method: 'delete'
  })
}

// 测试API Key
export function testKey(apiKey) {
  return request({
    url: '/apikey/test',
    method: 'post',
    data: { apiKey }
  })
}
