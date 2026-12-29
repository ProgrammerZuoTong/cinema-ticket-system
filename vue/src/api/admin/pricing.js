import request from '../request'

export const getPricing = () => request.get('/admin/pricing')
export const updatePricing = (data) => request.put('/admin/pricing', data)
