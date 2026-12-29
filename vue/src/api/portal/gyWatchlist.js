import request from '../request'

// 查询当前用户想看/看过状态、人数与评价资格
export const getWatchState = (movieId) => request.get(`/movies/${movieId}/watch`)

// 标记想看
export const addWatch = (movieId) => request.post(`/movies/${movieId}/watch`)

// 标记看过（标记后可写评价）
export const markSeen = (movieId) => request.post(`/movies/${movieId}/seen`)

// 取消想看 / 看过
export const removeWatch = (movieId) => request.delete(`/movies/${movieId}/watch`)

// 我的片单（type：1 想看 2 看过，不传返回全部）
export const getMyWatchlist = (params) => request.get('/my/watchlist', { params })
