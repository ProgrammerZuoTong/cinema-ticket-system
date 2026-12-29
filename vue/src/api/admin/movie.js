import request from '../request'

// 电影分页列表
export const getAdminMovies = (params) => request.get('/admin/movies', { params })
// 新增电影
export const createMovie = (data) => request.post('/admin/movies', data)
// 编辑电影
export const updateMovie = (id, data) => request.put(`/admin/movies/${id}`, data)
// 删除电影
export const deleteMovie = (id) => request.delete(`/admin/movies/${id}`)
