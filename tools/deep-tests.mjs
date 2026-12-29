// 深度边界测试（57 项断言：Token 禁用校验、筛选排序、评论隐藏联动、上传大小、退票时限、5 用户并发、座位类型、超时任务）
// 运行前提：后端 8080 已启动，且刚导入 db/demo.sql；测试会改动业务数据，结束后请重新导入 demo.sql 重置
import { spawnSync } from 'node:child_process'
import fs from 'node:fs'

const ROOT = 'http://localhost:8080'
const BASE = ROOT + '/api/gy/v1'
let pass = 0, fail = 0
const ok = (cond, name, extra = '') => { if (cond) { pass++; console.log('  PASS', name) } else { fail++; console.log('  FAIL', name, extra) } }

async function call(path, { method = 'GET', body, token, raw } = {}) {
  const headers = { ...(raw ? {} : { 'Content-Type': 'application/json' }), ...(token ? { Authorization: 'Bearer ' + token } : {}) }
  const res = await fetch(BASE + path, { method, headers, body: body === undefined ? undefined : (raw ? body : JSON.stringify(body)) })
  const text = await res.text()
  try { return JSON.parse(text) } catch { return { code: res.status, raw: text.slice(0, 100) } }
}
const login = async (username, password, loginType = 'user') => (await call('/auth/login', { method: 'POST', body: { username, password, loginType } }))
const pad = (n) => String(n).padStart(2, '0')
const fmtLocal = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
const dateOffset = (n) => { const d = new Date(Date.now() + n * 86400000); return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}` }
const mysql = (sql) => spawnSync('D:/rj/MySQL/MySQL Server 8.0/bin/mysql.exe', ['-uroot', '-p3.1415926', '--default-character-set=utf8mb4', 'gy_cinema', '-e', sql], { encoding: 'utf8' }).stdout

const admin = await login('admin', 'admin123', 'admin')
const at = admin.data.token
const user1 = await login('user1', '123456')
const u1 = user1.data.token

console.log('== 1. Token 与账号状态（新增强校验） ==')
const u5 = await login('user5', '123456')
const u5t = u5.data.token
ok((await call('/orders/my', { token: u5t })).code === 200, 'user5 正常态旧 Token 可用')
const u5id = u5.data.user.id
ok((await call(`/admin/users/${u5id}/status`, { method: 'PUT', token: at, body: { status: 0 } })).code === 200, '管理员禁用 user5')
const disabledRes = await call('/orders/my', { token: u5t })
ok(disabledRes.code === 403 && disabledRes.msg.includes('禁用'), '账号被禁用后已签发 Token 立即失效（403）', JSON.stringify(disabledRes))
ok((await call('/movies/home', { token: u5t })).code === 200, '被禁用用户的 Token 访问公开接口不受影响')
await call(`/admin/users/${u5id}/status`, { method: 'PUT', token: at, body: { status: 1 } })
ok((await call('/orders/my', { token: u5t })).code === 200, '重新启用后旧 Token 恢复可用')
ok((await call('/orders/my', { token: 'bad.token.value' })).code === 401, '伪造 Token 返回 401')
ok((await call('/orders/my')).code === 401, '未携带 Token 返回 401')
ok((await call('/admin/users', { token: u1 })).code === 403, '普通用户访问后台返回 403')
ok((await call('/admin/users')).code === 401, '未登录访问后台返回 401')
const nf = await call('/not-exist-path')
ok(nf.code === 404, '不存在接口返回 code 404', JSON.stringify(nf))
const docsRes = await fetch(ROOT + '/v3/api-docs')
const docsJson = await docsRes.json()
ok(docsRes.status === 200 && !!docsJson.openapi && String(docsJson.info?.title || '').includes('光屿电影'), 'OpenAPI /v3/api-docs 可访问（HTTP 200）')
const docHtml = await fetch(ROOT + '/doc.html')
ok(docHtml.status === 200 && (await docHtml.text()).includes('html'), 'Knife4j /doc.html 可访问')
const img = await fetch(ROOT + '/uploads/demo/poster-1.jpg')
ok(img.status === 200 && (img.headers.get('content-type') || '').includes('image/jpeg'), '高清演示海报静态资源可访问')

console.log('== 2. 前台筛选 / 排序 / 分页 / 搜索 ==')
const all = await call('/movies?page=1&size=20')
ok(all.code === 200 && all.data.total === 8 && all.data.records.length === 8, '全部电影 8 条')
const byScore = (await call('/movies?sort=score')).data.records.map(m => Number(m.score))
ok(byScore.every((v, i) => i === 0 || byScore[i - 1] >= v), '按评分降序', byScore.join(','))
const byHeat = (await call('/movies?sort=heat')).data.records.map(m => Number(m.heat))
ok(byHeat.every((v, i) => i === 0 || byHeat[i - 1] >= v), '按热度降序', byHeat.join(','))
const byRelease = (await call('/movies?sort=release')).data.records.map(m => m.releaseDate)
ok(byRelease.every((v, i) => i === 0 || byRelease[i - 1] >= v), '按上映日期降序', byRelease.join(','))
const kw = await call('/movies?keyword=' + encodeURIComponent('陈浩'))
ok(kw.data.total === 2 && kw.data.records.map(m => m.title).sort().join('/') === ['哪吒之魔童闹海', '八仙！'].sort().join('/'), '关键词搜索（演员：陈浩）', JSON.stringify(kw.data.records?.map(m => m.title)))
const coming = await call('/movies?status=0')
ok(coming.data.total === 1 && coming.data.records[0].title === '流浪地球3', '即将上映筛选')
const anim = await call('/movies?category=' + encodeURIComponent('动画'))
ok(anim.data.total === 2 && anim.data.records.every(m => m.category.split(',').includes('动画')), '分类筛选（动画 2 部）', JSON.stringify(anim.data.records?.map(m => m.title)))
const scifi = await call('/movies?category=' + encodeURIComponent('科幻'))
ok(scifi.data.total === 1 && scifi.data.records[0].title === '流浪地球3', '分类筛选（科幻 1 部）')
const p1 = await call('/movies?page=1&size=3'); const p2 = await call('/movies?page=2&size=3'); const p3 = await call('/movies?page=3&size=3')
ok(p1.data.records.length === 3 && p2.data.records.length === 3 && p3.data.records.length === 2 && p1.data.total === 8, '分页 3 条/页共 3 页（3/3/2）')
const ids = new Set([...p1.data.records, ...p2.data.records, ...p3.data.records].map(m => m.id))
ok(ids.size === 8, '分页结果无重复且覆盖全部')
const ao = await call('/admin/orders?page=11&size=10', { token: at })
ok(ao.data.total === 106 && ao.data.records.length === 6, '后台订单分页第 11 页 6 条', `${ao.data.total}/${ao.data.records.length}`)
const combo = await call('/movies?category=' + encodeURIComponent('剧情') + '&status=1&keyword=' + encodeURIComponent('欢迎') + '&sort=score')
ok(combo.data.total === 1 && combo.data.records[0].title === '欢迎来龙餐馆', '分类+状态+关键词+排序 组合筛选')

console.log('== 3. 评论隐藏 / 显示联动前台 ==')
const pubBefore = await call('/movies/2/comments?page=1&size=20')
const detailBefore = await call('/movies/2')
const targetCid = pubBefore.data.records[0].id
ok((await call(`/admin/comments/${targetCid}/status`, { method: 'PUT', token: at, body: { status: 0 } })).code === 200, '后台隐藏一条评论')
const pubHidden = await call('/movies/2/comments?page=1&size=20')
const detailHidden = await call('/movies/2')
ok(!pubHidden.data.records.some(c => c.id === targetCid) && pubHidden.data.total === pubBefore.data.total - 1, '隐藏后前台评论列表不可见且数量减 1')
ok(detailHidden.data.commentCount === detailBefore.data.commentCount - 1, '隐藏后详情页评价数量同步减 1')
await call(`/admin/comments/${targetCid}/status`, { method: 'PUT', token: at, body: { status: 1 } })
const pubAfter = await call('/movies/2/comments?page=1&size=20')
ok(pubAfter.data.total === pubBefore.data.total, '重新显示后前台恢复')

console.log('== 4. 上传边界：超过 5MB 被拒 ==')
const big = new FormData()
big.append('file', new Blob([Buffer.alloc(6 * 1024 * 1024)], { type: 'image/png' }), 'big.png')
const bigRes = await (await fetch(BASE + '/files/upload', { method: 'POST', headers: { Authorization: 'Bearer ' + u1 }, body: big })).json()
ok(bigRes.code !== 200 && String(bigRes.msg).includes('5MB'), '超过 5MB 图片被拒', JSON.stringify(bigRes))

console.log('== 5. 退票 / 取消边界 ==')
// 5.1 距开场不足 30 分钟不可退票

// 使用独立测试影厅，避开演示影厅当天的排片（测试可在任意时刻运行）
const soonHall = await call('/admin/halls', { method: 'POST', token: at, body: { name: '深测临时厅' + Date.now().toString().slice(-4), type: '普通厅', rowCount: 2, colCount: 3 } })
let schSoon = null
for (const offset of [25, 55, 85]) {
  const soon = new Date(Date.now() + offset * 60000)
  const r = await call('/admin/schedules', { method: 'POST', token: at, body: { movieId: 5, hallId: soonHall.data.id, startTime: fmtLocal(soon), price: 40, version: '普通' } })
  if (r.code === 200 && r.data?.id) { schSoon = r; break }
}
ok(!!schSoon, '创建 25 分钟后开场的排片')
const sidSoon = schSoon.data.id
const mapSoon = await call('/orders/seat-map/' + sidSoon, { token: u1 })
const freeSoon = mapSoon.data.seats.find(s => s.status === 0 && s.seatType !== 0)
const ordSoon = await call('/orders', { method: 'POST', token: u1, body: { scheduleId: sidSoon, seatIds: [freeSoon.id] } })
ok(ordSoon.code === 200 && ordSoon.data.canRefund === false, '距开场 25 分钟的订单 canRefund=false')
const paidSoon = await call('/payments/pay', { method: 'POST', token: u1, body: { orderNo: ordSoon.data.orderNo, payMethod: 'WECHAT' } })
ok(paidSoon.code === 200 && paidSoon.data.status === 1 && paidSoon.data.canRefund === false, '已支付但距开场不足 30 分钟', paidSoon.msg)
const refSoon = await call(`/orders/${ordSoon.data.orderNo}/refund`, { method: 'POST', token: u1 })
ok(refSoon.code !== 200 && refSoon.msg.includes('无法退票'), '距开场不足 30 分钟退票被拒', JSON.stringify(refSoon))
const cancelPaid = await call(`/orders/${ordSoon.data.orderNo}/cancel`, { method: 'POST', token: u1 })
ok(cancelPaid.code !== 200, '已支付订单不可通过取消接口取消')
// 5.2 待支付订单不可退票
const schTomorrow = (await call('/movies/2/schedules?date=' + dateOffset(1))).data[0]
const mapT = await call('/orders/seat-map/' + schTomorrow.id, { token: u1 })
const freeT = mapT.data.seats.find(s => s.status === 0 && s.seatType !== 0)
const ordPend = await call('/orders', { method: 'POST', token: u1, body: { scheduleId: schTomorrow.id, seatIds: [freeT.id] } })
ok((await call(`/orders/${ordPend.data.orderNo}/refund`, { method: 'POST', token: u1 })).code !== 200, '待支付订单不可退票')
ok(ordPend.data.canRefund === false && ordPend.data.canComment === false, '待支付订单 canRefund/canComment 均为 false')
await call(`/orders/${ordPend.data.orderNo}/cancel`, { method: 'POST', token: u1 })

console.log('== 6. 5 用户并发抢同一座位 ==')
const tokens = []
for (const name of ['user1', 'user2', 'user3', 'user4', 'user5']) tokens.push((await login(name, '123456')).data.token)
const scDay2 = (await call('/movies/2/schedules?date=' + dateOffset(2))).data[0]
const mapDay2 = await call('/orders/seat-map/' + scDay2.id, { token: u1 })
const freeSeat = mapDay2.data.seats.find(s => s.status === 0 && s.seatType !== 0)
const results = await Promise.all(tokens.map(t => call('/orders', { method: 'POST', token: t, body: { scheduleId: scDay2.id, seatIds: [freeSeat.id] } })))
const winIdx = results.map((r, i) => r.code === 200 ? i : -1).filter(i => i >= 0)
ok(winIdx.length === 1, '5 个用户并发抢同一座位：恰好 1 人成功', JSON.stringify(results.map(r => [r.code, r.msg])))
if (winIdx.length === 1) {
  const win = results[winIdx[0]].data
  const again = await call('/admin/halls', { token: at })
  ok(again.code === 200, '后台接口正常')
  const cancelWin = await call(`/orders/${win.orderNo}/cancel`, { method: 'POST', token: tokens[winIdx[0]] })
  ok(cancelWin.code === 200 && cancelWin.data.status === 4, '并发获胜订单可正常取消释放座位')
}

console.log('== 7. 影厅座位类型（不可用/情侣/VIP）与场次联动 ==')
const hallName = '深测厅' + Date.now().toString().slice(-4)
const newHall = await call('/admin/halls', { method: 'POST', token: at, body: { name: hallName, type: '普通厅', rowCount: 1, colCount: 3 } })
ok(newHall.code === 200 && newHall.data.validSeats === 3, '新增 1×3 影厅（默认 3 个普通座）')
const hid = newHall.data.id
const cfg = await call(`/admin/halls/${hid}/seats`, { token: at })
const types = [0, 2, 3]
const saveCfg = await call(`/admin/halls/${hid}/seats`, { method: 'PUT', token: at, body: { seats: cfg.data.seats.map((s, i) => ({ rowNum: s.rowNum, colNum: s.colNum, seatType: types[i] })) } })
ok(saveCfg.code === 200 && saveCfg.data.validSeats === 2, '座位配置 [不可用, 情侣, VIP] → 有效座位 2')
const schDeep = await call('/admin/schedules', { method: 'POST', token: at, body: { movieId: 4, hallId: hid, startTime: `${dateOffset(5)} 10:00:00`, price: 30, version: '' } })
ok(schDeep.code === 200 && schDeep.data.totalSeats === 2 && schDeep.data.version === '普通', '测试厅排片：有效座位 2、版本留空默认"普通"', schDeep.msg)
const mapDeep = await call('/orders/seat-map/' + schDeep.data.id, { token: u1 })
const sA1 = mapDeep.data.seats.find(s => s.rowNum === 1 && s.colNum === 1)
const sA2 = mapDeep.data.seats.find(s => s.rowNum === 1 && s.colNum === 2)
const sA3 = mapDeep.data.seats.find(s => s.rowNum === 1 && s.colNum === 3)
ok(sA1.seatType === 0 && sA2.seatType === 2 && sA3.seatType === 3 && mapDeep.data.seats.length === 3, '选座图正确反映座位类型')
const ordBad = await call('/orders', { method: 'POST', token: u1, body: { scheduleId: schDeep.data.id, seatIds: [sA1.id] } })
ok(ordBad.code !== 200 && ordBad.msg.includes('不可用'), '不可用座位（通道）不可下单', JSON.stringify(ordBad))
const ordCouple = await call('/orders', { method: 'POST', token: u1, body: { scheduleId: schDeep.data.id, seatIds: [sA2.id] } })
ok(ordCouple.code === 200 && Math.abs(Number(ordCouple.data.totalAmount) - Number(sA2.price)) < 0.01 && ordCouple.data.seats[0] === 'A排2座', '情侣座可正常下单且金额按座位单价计算', `${ordCouple.data.totalAmount} vs ${sA2.price}`)
await call(`/orders/${ordCouple.data.orderNo}/cancel`, { method: 'POST', token: u1 })
ok((await call('/admin/schedules', { method: 'POST', token: at, body: { movieId: 999, hallId: hid, startTime: `${dateOffset(5)} 15:00:00`, price: 30, version: '普通' } })).code !== 200, '不存在的电影不可排片')
ok((await call('/admin/schedules', { method: 'POST', token: at, body: { movieId: 4, hallId: 999, startTime: `${dateOffset(5)} 15:00:00`, price: 30, version: '普通' } })).code !== 200, '不存在的影厅不可排片')
ok((await call('/admin/schedules', { method: 'POST', token: at, body: { movieId: 4, hallId: hid, startTime: `${dateOffset(5)} 15:00:00`, price: 0, version: '普通' } })).code !== 200, '票价为 0 不可排片')
const sch2 = await call('/admin/schedules', { method: 'POST', token: at, body: { movieId: 4, hallId: hid, startTime: `${dateOffset(5)} 15:00:00`, price: 30, version: 'IMAX' } })
ok(sch2.code === 200 && sch2.data.soldSeats === 0, '测试厅第二场排片（15:00 IMAX）')
// 取消第一场（无订单）→ 再验证第二场与新排片不冲突
await call(`/admin/schedules/${schDeep.data.id}/cancel`, { method: 'PUT', token: at })
const sch3 = await call('/admin/schedules', { method: 'POST', token: at, body: { movieId: 4, hallId: hid, startTime: `${dateOffset(5)} 10:00:00`, price: 30, version: '普通' } })
ok(sch3.code === 200, '已取消的排片不占用时段，可在同一时间重新排片（说明仍不可删厅）', sch3.msg)
ok((await call(`/admin/halls/${hid}`, { method: 'DELETE', token: at })).code !== 200, '存在排片记录的影厅不可删除')

console.log('== 8. 待支付订单超时自动取消（定时任务） ==')
// 新建一笔未来场次的待支付订单（不依赖演示数据中的待支付单，任意时刻可运行）
const pendSch = (await call('/movies/2/schedules?date=' + dateOffset(2))).data[0]
const pendMap = await call('/orders/seat-map/' + pendSch.id, { token: u1 })
const pendSeat = pendMap.data.seats.find(s => s.status === 0 && s.seatType !== 0)
const pendCreate = await call('/orders', { method: 'POST', token: u1, body: { scheduleId: pendSch.id, seatIds: [pendSeat.id] } })
const pend = pendCreate.data
ok(pendCreate.code === 200 && !!pend?.orderNo, '创建待支付订单（用于超时测试）', pend?.orderNo)
if (pend) {
  const beforeMap = await call('/orders/seat-map/' + pend.scheduleId, { token: u1 })
  const seatStates = pend.seats.map(l => beforeMap.data.seats.find(s => `${s.rowLabel}排${s.colNum}座` === l)?.status)
  ok(seatStates.every(s => s === 1), '超时前座位状态为锁定(1)', JSON.stringify(seatStates))
  mysql(`UPDATE gy_orders SET expire_time = DATE_SUB(NOW(), INTERVAL 2 MINUTE) WHERE order_no='${pend.orderNo}';`)
  let cancelled = false, waited = 0
  for (let i = 0; i < 15; i++) {
    await new Promise(r => setTimeout(r, 5000)); waited += 5
    const od = await call('/orders/' + pend.orderNo, { token: u1 })
    if (od.data?.status === 4) { cancelled = true; break }
  }
  ok(cancelled, `定时任务在 ${waited}s 内自动取消超时订单`, '')
  const afterMap = await call('/orders/seat-map/' + pend.scheduleId, { token: u1 })
  const afterStates = pend.seats.map(l => afterMap.data.seats.find(s => `${s.rowLabel}排${s.colNum}座` === l)?.status)
  ok(afterStates.every(s => s === 0), '超时取消后座位自动释放为可售(0)', JSON.stringify(afterStates))
  const payExpired = await call('/payments/pay', { method: 'POST', token: u1, body: { orderNo: pend.orderNo, payMethod: 'ALIPAY' } })
  ok(payExpired.code !== 200, '超时取消后的订单支付被拒', payExpired.msg)
}

console.log(`\n===== 深度测试结果：通过 ${pass}，失败 ${fail} =====`)
process.exit(fail ? 1 : 0)
