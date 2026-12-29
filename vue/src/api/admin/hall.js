import request from '../request'

export const getAdminHalls = (venueId) => request.get('/admin/halls', { params: venueId ? { venueId } : {} })
export const createHall = (data) => request.post('/admin/halls', data)
export const deleteHall = (id) => request.delete(`/admin/halls/${id}`)
export const getSeatConfig = (id) => request.get(`/admin/halls/${id}/seats`)
export const saveSeatConfig = (id, data) => request.put(`/admin/halls/${id}/seats`, data)
