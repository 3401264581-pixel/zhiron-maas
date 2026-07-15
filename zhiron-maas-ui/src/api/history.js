import request from '@/utils/request'

// 对话历史列表
export function listConversations(params) {
  return request({
    url: '/ai/history/list',
    method: 'get',
    params: params
  })
}

// 获取对话消息
export function getMessages(conversationId) {
  return request({
    url: '/ai/history/' + conversationId + '/messages',
    method: 'get'
  })
}

// 删除对话
export function deleteConversation(conversationId) {
  return request({
    url: '/ai/history/' + conversationId,
    method: 'delete'
  })
}
