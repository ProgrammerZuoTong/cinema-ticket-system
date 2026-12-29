import request from '../request'

export const getAdminSchedules = (params) => request.get('/admin/schedules', { params })
export const createSchedule = (data) => request.post('/admin/schedules', data)
export const cancelSchedule = (id) => request.put(`/admin/schedules/${id}/cancel`)
