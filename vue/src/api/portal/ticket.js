import request from '../request'

// 订单出票（幂等，返回电子票与二维码）
export const issueTicket = (orderNo) => request.post(`/orders/${orderNo}/ticket`)

// 查询订单电子票
export const getTicket = (orderNo) => request.get(`/orders/${orderNo}/ticket`)

// 凭二维码令牌查看票据（公开）
export const getTicketByToken = (token) => request.get('/tickets/view', { params: { token } })
