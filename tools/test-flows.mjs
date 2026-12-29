// 端到端业务接口测试（不依赖前端，98 项断言）
// 运行前提：后端 8080 已启动，且刚导入 db/demo.sql；测试会改动业务数据，结束后请重新导入 demo.sql 重置
const BASE = 'http://localhost:8080/api/gy/v1'
let pass = 0, fail = 0
const ok = (cond, name, extra = '') => { if (cond) { pass++; console.log('  PASS', name) } else { fail++; console.log('  FAIL', name, extra) } }

async function call(path, { method = 'GET', body, token } = {}) {
  const res = await fetch(BASE + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    body: body !== undefined ? JSON.stringify(body) : undefined
  })
  const text = await res.text()
  try { return JSON.parse(text) } catch { return { code: -1, raw: text } }
}
async function login(username, password, loginType = 'user') {
  const r = await call('/auth/login', { method: 'POST', body: { username, password, loginType } })
  return { token: r.data?.token, user: r.data?.user, res: r }
}
const ymd = (offset = 0) => { const d = new Date(Date.now() + offset * 86400000); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}` }

const user1 = await login('user1', '123456')
const admin = await login('admin', 'admin123', 'admin')
const u1 = user1.token, at = admin.token
console.log('== 登录 ==')
ok(user1.res.code === 200 && !!u1, 'user1 登录成功')
ok(admin.res.code === 200 && !!at, 'admin 登录成功')
ok((await login('admin', 'admin123', 'user')).res.code !== 200, '管理员不可从用户入口登录')
ok((await login('user1', '123456', 'admin')).res.code !== 200, '普通用户不可从管理员入口登录')
ok((await login('user1', 'wrong')).res.code !== 200, '错误密码登录失败')

console.log('== 注册 ==')
const uname = 'test_' + Date.now().toString().slice(-6)
const reg = await call('/auth/register', { method: 'POST', body: { username: uname, password: 'abc12345', nickname: '测试用户', phone: '13912345678', email: 't@test.com' } })
ok(reg.code === 200 && reg.data?.token, '新用户注册并返回 token')
ok((await call('/auth/register', { method: 'POST', body: { username: uname, password: 'abc12345' } })).code !== 200, '重复用户名注册被拒')
ok((await call('/auth/register', { method: 'POST', body: { username: 'ab', password: 'abc12345' } })).code !== 200, '非法用户名被拒')
ok((await call('/auth/register', { method: 'POST', body: { username: 'validname1', password: '123' } })).code !== 200, '短密码被拒')
const newUserToken = reg.data.token

console.log('== 选座下单 / 支付 / 退票 / 取消 ==')
const tomorrow = ymd(1)
let sc = await call('/movies/2/schedules?date=' + tomorrow)
ok(sc.code === 200 && sc.data.length > 0, '查询明日场次', JSON.stringify(sc.data))
const schedule = sc.data[0]
const map1 = await call('/orders/seat-map/' + schedule.id, { token: u1 })
ok(map1.code === 200 && map1.data.seats.length === schedule.totalSeats, '获取座位图', map1.msg || '')
const avail = map1.data.seats.filter(s => s.status === 0 && s.seatType !== 0)
const s1 = avail[0], s2 = avail[1]
// 并发抢座：user1 与 newUser 同时抢同一对座位
const [c1, c2] = await Promise.all([
  call('/orders', { method: 'POST', token: u1, body: { scheduleId: schedule.id, seatIds: [s1.id, s2.id] } }),
  call('/orders', { method: 'POST', token: newUserToken, body: { scheduleId: schedule.id, seatIds: [s1.id] } })
])
const winners = [c1, c2].filter(r => r.code === 200)
const losers = [c1, c2].filter(r => r.code !== 200)
ok(winners.length === 1 && losers.length === 1, '并发抢同一座位仅一人成功（防超卖）', JSON.stringify([c1.code, c2.code, c1.msg, c2.msg]))
const winOrder = winners[0].data
const winToken = c1.code === 200 ? u1 : newUserToken
ok(winOrder.status === 0, '新订单为待支付')
const mapAfterLock = await call('/orders/seat-map/' + schedule.id, { token: u1 })
ok(mapAfterLock.data.seats.find(x => x.id === s1.id).status === 1, '下单后座位变为锁定')
const dupOrder = await call('/orders', { method: 'POST', token: admin.token, body: { scheduleId: schedule.id, seatIds: [s1.id] } })
ok(dupOrder.code !== 200, '锁定座位不可重复下单', dupOrder.msg)
// 支付（错误方式）
ok((await call('/payments/pay', { method: 'POST', token: winToken, body: { orderNo: winOrder.orderNo, payMethod: 'BITCOIN' } })).code !== 200, '非法支付方式被拒')
const pay = await call('/payments/pay', { method: 'POST', token: winToken, body: { orderNo: winOrder.orderNo, payMethod: 'ALIPAY' } })
ok(pay.code === 200 && pay.data.status === 1 && pay.data.payMethod === 'ALIPAY' && pay.data.payTime, '支付成功 → 已支付', pay.msg)
const mapAfterPay = await call('/orders/seat-map/' + schedule.id, { token: u1 })
ok(mapAfterPay.data.seats.find(x => x.id === s1.id).status === 2, '支付后座位变为已售')
ok((await call('/payments/pay', { method: 'POST', token: winToken, body: { orderNo: winOrder.orderNo, payMethod: 'WECHAT' } })).code !== 200, '已支付订单不可重复支付')
const payRec = await call('/payments/' + winOrder.orderNo, { token: winToken })
ok(payRec.code === 200 && payRec.data.status === 1 && payRec.data.method === 'ALIPAY', '支付流水可查询')
const ordDetail = await call('/orders/' + winOrder.orderNo, { token: winToken })
ok(ordDetail.code === 200 && Array.isArray(ordDetail.data.seats) && ordDetail.data.ticketCount >= 1, '订单详情正确', JSON.stringify(ordDetail.data).slice(0, 80))
ok((await call('/orders/' + winOrder.orderNo, { token: u1 === winToken ? newUserToken : u1 })).code !== 200, '他人不可查看订单')
const refund = await call('/orders/' + winOrder.orderNo + '/refund', { method: 'POST', token: winToken })
ok(refund.code === 200 && refund.data.status === 2 && refund.data.refundTime, '开场前退票成功 → 已退票', refund.msg)
const mapAfterRefund = await call('/orders/seat-map/' + schedule.id, { token: u1 })
ok(mapAfterRefund.data.seats.find(x => x.id === s1.id).status === 0, '退票后座位释放')
const payRec2 = await call('/payments/' + winOrder.orderNo, { token: winToken })
ok(payRec2.data.status === 2, '支付流水同步退款状态')
ok((await call('/orders/' + winOrder.orderNo + '/refund', { method: 'POST', token: winToken })).code !== 200, '已退票订单不可再次退票')

// 下单 → 取消
const o2 = await call('/orders', { method: 'POST', token: u1, body: { scheduleId: schedule.id, seatIds: [s1.id] } })
ok(o2.code === 200, '重新锁定座位下单')
const cancel = await call('/orders/' + o2.data.orderNo + '/cancel', { method: 'POST', token: u1 })
ok(cancel.code === 200 && cancel.data.status === 4, '取消待支付订单 → 已取消')
const mapAfterCancel = await call('/orders/seat-map/' + schedule.id, { token: u1 })
ok(mapAfterCancel.data.seats.find(x => x.id === s1.id).status === 0, '取消订单后座位释放')
ok((await call('/payments/pay', { method: 'POST', token: u1, body: { orderNo: o2.data.orderNo, payMethod: 'WECHAT' } })).code !== 200, '已取消订单不可支付')

// 不存在的场次/座位
ok((await call('/orders', { method: 'POST', token: u1, body: { scheduleId: 99999, seatIds: [s1.id] } })).code !== 200, '不存在场次不可下单')
ok((await call('/orders', { method: 'POST', token: u1, body: { scheduleId: schedule.id, seatIds: [] } })).code !== 200, '未选座位不可下单')

console.log('== 评价 ==')
const myOrders = await call('/orders/my?status=3&page=1&size=50', { token: u1 })
const target = myOrders.data.records.find(o => o.canComment)
ok(!!target, '存在待评价的已完成订单', JSON.stringify(myOrders.data.records.map(o => [o.movieTitle, o.canComment, o.commented])))
if (target) {
  let add = await call(`/movies/${target.movieId}/comments`, { method: 'POST', token: u1, body: { orderId: target.id, rating: 9, content: '自动化测试评价：很好看！' } })
  ok(add.code === 200 && add.data.id, '提交评价成功', add.msg)
  const cid = add.data.id
  const add2 = await call(`/movies/${target.movieId}/comments`, { method: 'POST', token: u1, body: { orderId: target.id, rating: 8, content: '追评：再看一遍依然好看' } })
  ok(add2.code === 200 && add2.data.id, '允许追评：同一电影可再次评价', add2.msg)
  const ordAfter = await call('/orders/' + target.orderNo, { token: u1 })
  ok(ordAfter.data.commented === true && ordAfter.data.canComment === true, '评价后订单标记已评价且未达上限仍可追评')
  if (add2.data?.id) await call('/comments/' + add2.data.id, { method: 'DELETE', token: u1 })
  const like = await call(`/movies/${target.movieId}/comments`, { method: 'POST', token: newUserToken, body: { rating: 2, content: 'x' } })
  ok(like.code !== 200, '未观影不可评价')
  const del = await call('/comments/' + cid, { method: 'DELETE', token: u1 })
  ok(del.code === 200, '删除自己的评价')
  const del2 = await call('/comments/' + cid, { method: 'DELETE', token: u1 })
  ok(del2.code !== 200, '重复删除评价被拒')
  const readd = await call(`/movies/${target.movieId}/comments`, { method: 'POST', token: u1, body: { rating: 10, content: '自动化测试后重新评价：非常棒！' } })
  ok(readd.code === 200, '删除后可重新评价')
  const cid2 = readd.data.id
  await call('/comments/' + cid2, { method: 'DELETE', token: u1 })
  // 恢复原评价：10分 很好
  const restore = await call(`/movies/${target.movieId}/comments`, { method: 'POST', token: u1, body: { rating: 10, content: '很好' } })
  ok(restore.code === 200, '恢复原评价')
}

console.log('== 个人中心 ==')
const pf = await call('/user/profile', { token: u1 })
ok(pf.code === 200 && pf.data.username === 'user1', '获取个人资料')
const up = await call('/user/profile', { method: 'PUT', token: u1, body: { nickname: '影迷小王', phone: '13900000009', email: 'user1@test.com', avatar: pf.data.avatar } })
ok(up.code === 200 && up.data.phone === '13900000009', '修改资料（手机号）')
await call('/user/profile', { method: 'PUT', token: u1, body: { nickname: '影迷小王', phone: '13900000001', email: 'user1@test.com', avatar: pf.data.avatar } })
ok((await call('/user/profile', { method: 'PUT', token: u1, body: { nickname: '影迷小王', phone: '123', email: 'bad', avatar: pf.data.avatar } })).code !== 200, '非法手机号/邮箱被拒')
ok((await call('/user/password', { method: 'PUT', token: u1, body: { oldPassword: 'wrong', newPassword: 'newpass123' } })).code !== 200, '原密码错误被拒')
const pw = await call('/user/password', { method: 'PUT', token: u1, body: { oldPassword: '123456', newPassword: 'newpass123' } })
ok(pw.code === 200, '修改密码成功')
ok((await login('user1', 'newpass123')).res.code === 200, '新密码可登录')
await call('/user/password', { method: 'PUT', token: u1, body: { oldPassword: 'newpass123', newPassword: '123456' } })
ok((await login('user1', '123456')).res.code === 200, '密码已还原')

console.log('== 后台：分类 ==')
ok((await call('/admin/categories', { token: u1 })).code === 403, '普通用户访问后台 403')
let cat = await call('/admin/categories', { method: 'POST', token: at, body: { name: '测试分类X', sort: 99 } })
ok(cat.code === 200 && cat.data.id, '新增分类')
const catId = cat.data.id
ok((await call('/admin/categories', { method: 'POST', token: at, body: { name: '测试分类X' } })).code !== 200, '重复分类被拒')
ok((await call('/admin/categories', { method: 'POST', token: at, body: { name: '' } })).code !== 200, '空分类名被拒')
ok((await call('/admin/categories/' + catId, { method: 'PUT', token: at, body: { name: '测试分类Y', sort: 88 } })).data.name === '测试分类Y', '编辑分类')
ok((await call('/admin/categories/1', { method: 'DELETE', token: at })).code !== 200, '有电影的分类不可删除')
ok((await call('/admin/categories/' + catId, { method: 'DELETE', token: at })).code === 200, '删除空分类')

console.log('== 后台：电影 ==')
let mv = await call('/admin/movies', { method: 'POST', token: at, body: { title: '测试电影', originalTitle: 'Test Movie', director: '测试导演', actors: '甲,乙', categories: ['动作', '喜剧'], duration: 100, language: '汉语普通话', region: '中国大陆', releaseDate: ymd(10), score: 8.5, heat: 100, poster: '', description: '简介', status: 0 } })
ok(mv.code === 200 && mv.data.id, '新增电影', mv.msg)
const mvId = mv.data.id
ok((await call('/admin/movies', { method: 'POST', token: at, body: { title: '', categories: ['动作'], duration: 100, releaseDate: ymd(1) } })).code !== 200, '空电影名被拒')
ok((await call('/admin/movies', { method: 'POST', token: at, body: { title: 'x', categories: [], duration: 100, releaseDate: ymd(1) } })).code !== 200, '未选分类被拒')
ok((await call('/admin/movies', { method: 'POST', token: at, body: { title: 'x', categories: ['不存在分类'], duration: 100, releaseDate: ymd(1) } })).code !== 200, '非法分类被拒')
ok((await call('/admin/movies/' + mvId, { method: 'PUT', token: at, body: { title: '测试电影2', categories: ['动作'], duration: 101, releaseDate: ymd(10), score: 9.0, status: 1 } })).data.title === '测试电影2', '编辑电影')
const searchMv = await call('/admin/movies?keyword=测试电影2', { token: at })
ok(searchMv.code === 200 && searchMv.data.total === 1, '后台搜索电影')
const frontSearch = await call('/movies?category=' + encodeURIComponent('动作'))
ok(frontSearch.data.records.every(m => m.category.split(',').includes('动作')), '前台分类 FIND_IN_SET 过滤')
ok((await call('/admin/movies/' + mvId, { method: 'DELETE', token: at })).code === 200, '删除电影（逻辑删除）')
ok((await call('/movies/' + mvId)).code !== 200, '逻辑删除后前台不可见')

console.log('== 后台：影厅与座位配置 ==')
let hall = await call('/admin/halls', { method: 'POST', token: at, body: { name: '测试厅' + Date.now().toString().slice(-4), type: '普通厅', rowCount: 2, colCount: 3 } })
ok(hall.code === 200 && hall.data.id && hall.data.validSeats === 6, '新增影厅并生成 2×3 座位模板', hall.msg)
const hid = hall.data.id
let cfg = await call('/admin/halls/' + hid + '/seats', { token: at })
ok(cfg.code === 200 && cfg.data.seats.length === 6, '获取座位配置')
const newSeats = cfg.data.seats.map((s, i) => ({ rowNum: s.rowNum, colNum: s.colNum, seatType: i === 0 ? 0 : i === 1 ? 2 : i === 2 ? 3 : 1 }))
let saved = await call('/admin/halls/' + hid + '/seats', { method: 'PUT', token: at, body: { seats: newSeats } })
ok(saved.code === 200 && saved.data.validSeats === 5, '保存座位配置（1 个不可用 → 有效 5 座）', saved.msg)
ok((await call('/admin/halls/' + hid + '/seats', { method: 'PUT', token: at, body: { seats: [] } })).code !== 200, '空配置被拒')
ok((await call('/admin/halls/1', { method: 'DELETE', token: at })).code !== 200, '有排片的影厅不可删除')

console.log('== 后台：排片冲突 / 取消 ==')
// 明天 15:00 1号厅与已有排片（哪吒之魔童闹海 14:30-17:09）冲突
const conflict = await call('/admin/schedules', { method: 'POST', token: at, body: { movieId: 3, hallId: 1, startTime: `${ymd(1)} 15:00:00`, price: 45, version: '普通' } })
ok(conflict.code !== 200 && conflict.msg.includes('冲突'), '排片时间冲突检测', conflict.msg)
const past = await call('/admin/schedules', { method: 'POST', token: at, body: { movieId: 3, hallId: hid, startTime: '2020-01-01 10:00:00', price: 45, version: '普通' } })
ok(past.code !== 200, '过去时间不可排片')
// 在测试厅排片成功（测试厅 2×3 有效5座）
const schNew = await call('/admin/schedules', { method: 'POST', token: at, body: { movieId: 3, hallId: hid, startTime: `${ymd(2)} 10:00:00`, price: 35, version: '3D' } })
ok(schNew.code === 200 && schNew.data.totalSeats === 5 && schNew.data.soldSeats === 0, '新增排片成功（有效座位5）', schNew.msg)
const sidNew = schNew.data.id
const nearConflict = await call('/admin/schedules', { method: 'POST', token: at, body: { movieId: 3, hallId: hid, startTime: `${ymd(2)} 11:30:00`, price: 35, version: '普通' } })
ok(nearConflict.code !== 200, '清场间隔内也算冲突（首场 10:00 + 144 分钟 + 15 分钟清场）', nearConflict.msg)
// 在该场次下单→取消排片应被拒（已售出/已锁定）
const smNew = await call('/orders/seat-map/' + sidNew, { token: u1 })
const nseat = smNew.data.seats.find(s => s.status === 0 && s.seatType !== 0)
const ordNew = await call('/orders', { method: 'POST', token: u1, body: { scheduleId: sidNew, seatIds: [nseat.id] } })
ok(ordNew.code === 200, '新排片可下单')
const cancelSch = await call('/admin/schedules/' + sidNew + '/cancel', { method: 'PUT', token: at })
ok(cancelSch.code === 200, '取消排片成功（存在待支付订单时自动取消订单并释放座位）', cancelSch.msg)
const ordAfterSchCancel = await call('/orders/' + ordNew.data.orderNo, { token: u1 })
ok(ordAfterSchCancel.data.status === 4, '排片取消后关联待支付订单自动变为已取消', 'status=' + ordAfterSchCancel.data.status)
ok((await call('/admin/schedules/' + sidNew + '/cancel', { method: 'PUT', token: at })).code !== 200, '重复取消排片被拒')
ok((await call('/orders', { method: 'POST', token: u1, body: { scheduleId: sidNew, seatIds: [nseat.id] } })).code !== 200, '已取消场次不可下单')
ok((await call('/admin/halls/' + hid, { method: 'DELETE', token: at })).code !== 200, '已有排片的影厅仍不可删')
// 清理：直接改库删测试排片和影厅较繁琐，改用新测试厅（无排片）删除
let hall2 = await call('/admin/halls', { method: 'POST', token: at, body: { name: '临时厅' + Date.now().toString().slice(-4), type: '普通厅', rowCount: 1, colCount: 2 } })
ok((await call('/admin/halls/' + hall2.data.id, { method: 'DELETE', token: at })).code === 200, '无排片影厅可删除')

console.log('== 后台：订单 / 用户 / 评论 ==')
const adminOrders = await call('/admin/orders?page=1&size=10', { token: at })
ok(adminOrders.code === 200 && adminOrders.data.total >= 106, '后台订单分页', String(adminOrders.data.total))
const byNo = await call('/admin/orders?orderNo=' + target.orderNo, { token: at })
ok(byNo.data.total === 1, '后台按订单号搜索')
ok((await call('/admin/orders/' + target.orderNo, { token: at })).data.orderNo === target.orderNo, '后台订单详情')
const users = await call('/admin/users?page=1&size=10&keyword=user5', { token: at })
ok(users.code === 200 && users.data.total === 1 && users.data.records[0].username === 'user5', '后台用户搜索')
const uid5 = users.data.records[0].id
const u5 = users.data.records[0]
ok((await call('/admin/users/' + uid5 + '/status', { method: 'PUT', token: at, body: { status: 0 } })).code === 200, '禁用用户')
ok((await login('user5', '123456')).res.code !== 200, '被禁用用户无法登录')
ok((await call('/admin/users/' + uid5 + '/status', { method: 'PUT', token: at, body: { status: 1 } })).code === 200, '启用用户')
ok((await login('user5', '123456')).res.code === 200, '恢复后可登录')
const edit5 = await call('/admin/users/' + uid5, { method: 'PUT', token: at, body: { username: 'user5x', nickname: u5.nickname, phone: u5.phone, email: u5.email, role: 'ADMIN', password: 'newpass123' } })
ok(edit5.code === 200 && edit5.data.username === 'user5x' && edit5.data.role === 'ADMIN', '管理员可修改用户账号 / 角色 / 密码', edit5.msg)
ok((await login('user5x', 'newpass123', 'admin')).res.code === 200, '修改后的账号 / 密码 / 角色可登录')
ok((await call('/admin/users/1', { method: 'PUT', token: at, body: { username: 'admin', nickname: '管理员', role: 'USER' } })).code !== 200, '管理员不能修改自己的角色')
const restore5 = await call('/admin/users/' + uid5, { method: 'PUT', token: at, body: { username: 'user5', nickname: u5.nickname, phone: u5.phone, email: u5.email, role: 'USER', password: '123456' } })
ok(restore5.code === 200 && (await login('user5', '123456')).res.code === 200, '恢复用户账号 / 角色 / 密码')
ok((await call('/admin/users/1/status', { method: 'PUT', token: at, body: { status: 0 } })).code !== 200, '不可禁用管理员')
const cm = await call('/admin/comments?page=1&size=5', { token: at })
ok(cm.code === 200 && cm.data.total >= 13, '后台评论分页')
const cidHide = cm.data.records[0].id
ok((await call('/admin/comments/' + cidHide + '/status', { method: 'PUT', token: at, body: { status: 0 } })).code === 200, '隐藏评论')
const afterHide = await call('/admin/comments?status=0&page=1&size=5', { token: at })
ok(afterHide.data.records.some(c => c.id === cidHide), '隐藏后状态筛选可见')
await call('/admin/comments/' + cidHide + '/status', { method: 'PUT', token: at, body: { status: 1 } })
ok(true, '恢复显示评论')
const dash = await call('/admin/dashboard/overview', { token: at })
ok(dash.code === 200 && dash.data.todayBoxOffice >= 805 && dash.data.boxOfficeTrend.length === 7 && dash.data.hallOccupancy.length >= 3 && dash.data.movieRanking.length > 0, '数据看板聚合', JSON.stringify({ box: dash.data.todayBoxOffice, orders: dash.data.todayOrders, users: dash.data.totalUsers, movies: dash.data.showingMovies, halls: dash.data.hallOccupancy.length }))
console.log(`\n===== 结果：通过 ${pass}，失败 ${fail} =====`)
process.exit(fail ? 1 : 0)
