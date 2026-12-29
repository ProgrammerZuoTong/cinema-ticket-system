import request from '../request'

// 后台门店列表（可按城市筛选）
export const getAdminVenues = (cityCode) => request.get('/admin/venues', { params: cityCode ? { cityCode } : {} })

// 城市选项
export const getAdminCities = () => request.get('/admin/venues/cities')

// 新增门店
export const createVenue = (data) => request.post('/admin/venues', data)

// 编辑门店
export const updateVenue = (data) => request.put('/admin/venues', data)

// 启停门店
export const toggleVenueStatus = (id) => request.put(`/admin/venues/${id}/status`)

// 删除门店
export const deleteVenue = (id) => request.delete(`/admin/venues/${id}`)
