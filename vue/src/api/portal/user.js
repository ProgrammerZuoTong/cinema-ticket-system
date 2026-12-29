import request from '../request'

// 「我的」中心概览（会员等级、消费与统计）
export const getOverview = () => request.get('/user/overview')

// 个人资料
export const getProfile = () => request.get('/user/profile')

// 修改个人资料
export const updateProfile = (data) => request.put('/user/profile', data)

// 修改密码
export const updatePassword = (data) => request.put('/user/password', data)

// 上传图片（海报 / 头像）
export const uploadFile = (file) => {
  const form = new FormData()
  form.append('file', file)
  return request.post('/files/upload', form, { headers: { 'Content-Type': 'multipart/form-data' } })
}
