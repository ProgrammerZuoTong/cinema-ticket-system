import request from '../request'

// 选座页座位图
export const getSeatMap = (scheduleId) => request.get(`/orders/seat-map/${scheduleId}`)

// 选座下单（锁定座位）
export const createOrder = (data) => request.post('/orders', data)

// 我的订单
export const getMyOrders = (params) => request.get('/orders/my', { params })

// 订单详情
export const getOrderDetail = (orderNo) => request.get(`/orders/${orderNo}`)

// 取消待支付订单
export const cancelOrder = (orderNo) => request.post(`/orders/${orderNo}/cancel`)

// 退票
export const refundOrder = (orderNo) => request.post(`/orders/${orderNo}/refund`)
