import request from '../request'

// 数据看板总览
export const getDashboardOverview = () => request.get('/admin/dashboard/overview')
