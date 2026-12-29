import request from '../request'

// 后台操作日志分页
export const getAuditLogs = (params) => request.get('/admin/audit-logs', { params })
