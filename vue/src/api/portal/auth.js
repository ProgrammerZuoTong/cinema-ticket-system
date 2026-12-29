import request from '../request'

// 登录（loginType: user / admin）
export const login = (data) => request.post('/auth/login', data)

// 注册
export const register = (data) => request.post('/auth/register', data)

// 获取图形验证码
export const getCaptcha = () => request.get('/auth/captcha')

// 忘记密码-发送重置码
export const sendResetCode = (data) => request.post('/auth/forgot/send', data)

// 忘记密码-重置密码
export const resetPassword = (data) => request.post('/auth/forgot/reset', data)
