import request from '../request'

// 地区列表（城市 / 拼音首字母 / 行政区 / 商圈）
export const getCinemaRegions = () => request.get('/cinema/regions')

// 门店列表（cityCode / district / area 可选）
export const getCinemaVenues = (params) => request.get('/cinema/venues', { params })

// 门店详情（含地址与今日场次）
export const getCinemaVenue = (id) => request.get(`/cinema/venues/${id}`)

// 门店影厅列表（venueId 缺省为光屿中心店）
export const getCinemaHalls = (venueId) => request.get('/cinema/halls', { params: venueId ? { venueId } : {} })

// 门店排片表（date: yyyy-MM-dd；movieId / venueId 可选）
export const getCinemaSchedules = (params) => request.get('/cinema/schedules', { params })
