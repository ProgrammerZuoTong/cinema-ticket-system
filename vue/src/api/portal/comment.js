import request from '../request'

// 电影评论列表
export const getMovieComments = (movieId, params) => request.get(`/movies/${movieId}/comments`, { params })

// 发布评论
export const addComment = (movieId, data) => request.post(`/movies/${movieId}/comments`, data)

// 删除我的评论
export const deleteComment = (id) => request.delete(`/comments/${id}`)

// 我的评价
export const getMyComments = (params) => request.get('/comments/my', { params })
