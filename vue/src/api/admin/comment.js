import request from '../request'

export const getAdminComments = (params) => request.get('/admin/comments', { params })
export const getCommentConfig = () => request.get('/admin/comments/config')
export const updateCommentConfig = (maxPerMovie) => request.put('/admin/comments/config', { maxPerMovie })
export const updateCommentStatus = (id, status) => request.put(`/admin/comments/${id}/status`, { status })
export const updateComment = (id, data) => request.put(`/admin/comments/${id}`, data)
export const deleteComment = (id) => request.delete(`/admin/comments/${id}`)
