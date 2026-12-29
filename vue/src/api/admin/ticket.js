import request from '../request'

export const getAdminTickets = (params) => request.get('/admin/tickets', { params })
export const verifyTicket = (code) => request.post('/admin/tickets/verify', { code })
