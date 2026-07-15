import request from '@/utils/request'

// 查询余额
export function getBalance() {
  return request({
    url: '/wallet/balance',
    method: 'get'
  })
}

// 充值
export function recharge(data) {
  return request({
    url: '/wallet/recharge',
    method: 'post',
    data: data
  })
}

// 交易记录
export function getTransactions() {
  return request({
    url: '/wallet/transactions',
    method: 'get'
  })
}
