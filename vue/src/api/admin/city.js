import request from '../request'

// 城市列表
export const getCities = () => request.get('/admin/cities')

// 新增城市
export const createCity = (data) => request.post('/admin/cities', data)

// 编辑城市
export const updateCity = (data) => request.put('/admin/cities', data)

// 删除城市
export const deleteCity = (id) => request.delete(`/admin/cities/${id}`)
