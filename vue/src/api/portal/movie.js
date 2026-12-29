import request from '../request'

// 首页聚合数据
export const getHome = () => request.get('/movies/home')

// 电影分页列表
export const getMovies = (params) => request.get('/movies', { params })

// 电影详情
export const getMovieDetail = (id) => request.get(`/movies/${id}`)

// 分类列表
export const getCategories = () => request.get('/categories')

// 某电影某天的可售场次
export const getSchedules = (movieId, date, venueId) => request.get(`/movies/${movieId}/schedules`, { params: { date, venueId } })
