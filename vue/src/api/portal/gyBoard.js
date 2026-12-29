import request from '../request'

// 榜单：boxoffice 票房榜 / rating 口碑榜 / want 期待榜
export const getBoards = (type) => request.get('/boards', { params: { type } })
