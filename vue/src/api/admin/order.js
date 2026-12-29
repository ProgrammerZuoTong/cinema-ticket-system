import request from '../request'

export const getAdminOrders = (params) => request.get('/admin/orders', { params })
export const getAdminOrderDetail = (orderNo) => request.get(`/admin/orders/${orderNo}`)
