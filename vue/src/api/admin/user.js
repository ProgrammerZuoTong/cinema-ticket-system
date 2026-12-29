import request from '../request'

export const getAdminUsers = (params) => request.get('/admin/users', { params })
export const updateUserStatus = (id, status) => request.put(`/admin/users/${id}/status`, { status })
export const updateAdminUser = (id, data) => request.put(`/admin/users/${id}`, data)
