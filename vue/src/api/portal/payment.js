import request from '../request'

// 模拟支付宝 / 微信支付
export const payOrder = (data) => request.post('/payments/pay', data)
