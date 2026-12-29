// 新增用户能力验收（参考主流票务平台结构）：看过与写评价、榜单、影院排片、我的中心
// 运行前提：后端 8080 + 前端 5173 + 无头 Edge 9333 已启动，且刚导入 db/demo.sql
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const OUT = path.join(path.dirname(fileURLToPath(import.meta.url)), 'out')
fs.mkdirSync(OUT, { recursive: true })
const API = 'http://localhost:8080/api/gy/v1'
const WEB = 'http://localhost:5173'
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
let pass = 0, fail = 0
const failures = []
const ok = (cond, name, detail = '') => {
  if (cond) { pass++; console.log('  PASS', name) }
  else { fail++; failures.push(name + (detail ? ' | ' + detail : '')); console.log('  FAIL', name, detail) }
}
async function call(p, { method = 'GET', body, token } = {}) {
  const res = await fetch(API + p, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    body: body !== undefined ? JSON.stringify(body) : undefined
  })
  const text = await res.text()
  try { return JSON.parse(text) } catch { return { code: -1, raw: text.slice(0, 120) } }
}
const pad = (n) => String(n).padStart(2, '0')
const ymd = (offset = 0) => {
  const d = new Date()
  d.setDate(d.getDate() + offset)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/* ================= 一、接口层 ================= */
console.log('== 1. 看过与评价 ==')
const u1Login = await call('/auth/login', { method: 'POST', body: { username: 'user1', password: '123456' } })
const u1 = u1Login.data.token
const uname = 'my' + Date.now().toString().slice(-8)
const reg = await call('/auth/register', { method: 'POST', body: { username: uname, password: 'abc12345', nickname: '榜单测试员' } })
const tok = reg.data?.token
ok(!!u1 && !!tok, 'user1 登录、新用户注册成功')

ok((await call('/movies/5/watch')).code === 401, '未登录查询标记状态 → 401')
const st0 = await call('/movies/5/watch', { token: tok })
ok(st0.code === 200 && st0.data.watched === false && st0.data.seen === false && st0.data.markType === 0 && st0.data.canComment === false, '新用户初始未标记、不可评价', JSON.stringify(st0.data))
const badCmt = await call('/movies/5/comments', { method: 'POST', token: tok, body: { rating: 8, content: '还没看过就评价' } })
ok(badCmt.code !== 200 && String(badCmt.msg).includes('标记看过'), '未标记看过 / 未观影不能评价', badCmt.msg)
const seen1 = await call('/movies/5/seen', { method: 'POST', token: tok })
ok(seen1.code === 200 && seen1.data.seen === true && seen1.data.watched === false && seen1.data.markType === 2 && seen1.data.seenCount === 1 && seen1.data.canComment === true, '标记看过成功且获得评价资格', JSON.stringify(seen1.data))
const seenDup = await call('/movies/5/seen', { method: 'POST', token: tok })
ok(seenDup.code !== 200, '重复标记看过被拒')

const cmt = await call('/movies/5/comments', { method: 'POST', token: tok, body: { rating: 8.5, content: 'UI 标记看过评价：南京照相馆太震撼了' } })
ok(cmt.code === 200 && cmt.data.purchased === false && cmt.data.orderId === null && cmt.data.movieTitle === '南京照相馆' && Number(cmt.data.rating) === 8.5, '标记看过后可评价且标记为「看过」（非购票）', JSON.stringify(cmt.data || cmt.msg))
const commentId = cmt.data?.id
const st1 = await call('/movies/5/watch', { token: tok })
ok(st1.data.commented === true && Number(st1.data.myRating) === 8.5 && st1.data.commentCount === 1 && st1.data.canComment === true, '评价后状态同步：已评价且仍可追评', JSON.stringify(st1.data))
const pub = await call('/movies/5/comments?page=1&size=20')
ok(pub.code === 200 && pub.data.records.some((c) => c.id === commentId && c.purchased === false), '影片评价列表展示新评价并带「看过」来源', JSON.stringify(pub.data.records?.[0]))
const mine = await call('/comments/my', { token: tok })
ok(mine.code === 200 && mine.data.total === 1 && mine.data.records[0].movieTitle === '南京照相馆' && mine.data.records[0].purchased === false, '我的影评包含新评价')
const seenList = await call('/my/watchlist?type=2', { token: tok })
ok(seenList.code === 200 && seenList.data.total === 1 && seenList.data.records[0].movieId === 5 && seenList.data.records[0].markType === 2 && seenList.data.records[0].commented === true, '我的看过片单包含影片且显示已评价', JSON.stringify(seenList.data.records?.[0]))
ok((await call('/my/watchlist?type=1', { token: tok })).data.total === 0, '看过影片不会出现在想看片单')

const delCmt = await call('/comments/' + commentId, { method: 'DELETE', token: tok })
ok(delCmt.code === 200, '删除我的评价')
const st2 = await call('/movies/5/watch', { token: tok })
ok(st2.data.commented === false && st2.data.canComment === true, '删除评价后恢复评价资格（仍为看过）')
const delMark = await call('/movies/5/watch', { method: 'DELETE', token: tok })
ok(delMark.code === 200 && delMark.data.seen === false && delMark.data.seenCount === 0 && delMark.data.watched === false && delMark.data.canComment === false, '取消看过成功且人数归零')
ok((await call('/movies/5/comments', { method: 'POST', token: tok, body: { rating: 9, content: '取消看过后再评价' } })).code !== 200, '取消看过后不可评价')
const want1 = await call('/movies/5/watch', { method: 'POST', token: tok })
ok(want1.code === 200 && want1.data.watched === true && want1.data.seen === false && want1.data.watchCount === 1, '标记想看成功')
const switchSeen = await call('/movies/5/seen', { method: 'POST', token: tok })
ok(switchSeen.code === 200 && switchSeen.data.seen === true && switchSeen.data.watched === false && switchSeen.data.watchCount === 0 && switchSeen.data.seenCount === 1, '想看 → 看过 状态切换（人数分别统计）', JSON.stringify(switchSeen.data))
const switchWant = await call('/movies/5/watch', { method: 'POST', token: tok })
ok(switchWant.code === 200 && switchWant.data.watched === true && switchWant.data.seen === false && switchWant.data.watchCount === 1 && switchWant.data.seenCount === 0, '看过 → 想看 状态切换')
ok((await call('/movies/5/watch', { method: 'DELETE', token: tok })).code === 200, '清理测试标记')
const u1Want = await call('/my/watchlist?type=1', { token: u1 })
ok(u1Want.code === 200 && u1Want.data.total === 2 && u1Want.data.records.every((m) => m.markType === 1), 'user1 想看片单 2 部')
ok((await call('/my/watchlist?type=2', { token: u1 })).data.total === 0, 'user1 看过片单初始为空')

console.log('== 2. 榜单接口 ==')
const box = await call('/boards?type=boxoffice')
ok(box.code === 200 && box.data.length >= 5 && box.data.every((m) => Number(m.boxOffice) > 0), '票房榜返回有票房影片', String(box.data?.length))
ok(box.data[0].title === '镖人：风起大漠' && Number(box.data[0].boxOffice) === 2145, '票房榜第一为《镖人：风起大漠》¥2145', JSON.stringify(box.data?.[0]))
ok(box.data.every((m, i) => i === 0 || Number(box.data[i - 1].boxOffice) >= Number(m.boxOffice)), '票房榜按累计票房降序')
ok(box.data.every((m) => !!m.poster && !!m.releaseDate && !!m.title), '票房榜条目含海报与上映日期')
const rate = await call('/boards?type=rating')
ok(rate.code === 200 && rate.data.length === 7 && rate.data.every((m) => m.status === 1), '口碑榜仅含正在热映（7 部）')
ok(rate.data[0].title === '欢迎来龙餐馆' && Number(rate.data[0].score) === 8.7, '口碑榜第一为《欢迎来龙餐馆》8.7 分', JSON.stringify(rate.data?.[0]))
ok(rate.data.every((m, i) => i === 0 || Number(rate.data[i - 1].score) >= Number(m.score)), '口碑榜按评分降序')
const want = await call('/boards?type=want')
ok(want.code === 200 && want.data.length === 8, '期待榜包含全部 8 部影片（含待映）')
ok(want.data.find((m) => m.movieId === 2)?.wantCount === 1 && want.data.find((m) => m.movieId === 4)?.wantCount === 1 && want.data.find((m) => m.movieId === 4)?.status === 0, '期待榜想看人数与待映影片正确')
ok(want.data.every((m, i) => i === 0 || want.data[i - 1].wantCount >= m.wantCount), '期待榜按想看人数降序')
const badType = await call('/boards?type=xxx')
ok(badType.code === 200 && badType.data.length === 7 && badType.data[0].title === '欢迎来龙餐馆', '未知榜单类型回退口碑榜')

console.log('== 3. 影院接口 ==')
const halls = await call('/cinema/halls')
ok(halls.code === 200 && halls.data.length === 3, '影院影厅列表 3 个影厅', String(halls.data?.length))
ok(halls.data.map((h) => h.totalSeats).join(',') === '80,80,96' && halls.data.some((h) => h.type === 'IMAX') && halls.data.some((h) => h.type === '4DX'), '影厅座位数与类型正确')
const tm = ymd(1)
const sch = await call('/cinema/schedules?date=' + tm)
ok(sch.code === 200 && sch.data.length === 5, '明日影院排片 5 场', String(sch.data?.length))
ok(sch.data.every((s) => s.movieTitle && s.hallName && Number(s.price) > 0 && s.remainSeats <= s.totalSeats && s.moviePoster), '排片条目字段完整（影片/影厅/价格/余座/海报）')
ok(sch.data.every((s, i) => i === 0 || sch.data[i - 1].startTime <= s.startTime), '排片按开场时间升序')
const sch2 = await call('/cinema/schedules?date=' + tm + '&movieId=2')
ok(sch2.code === 200 && sch2.data.length === 1 && sch2.data[0].movieTitle === '欢迎来龙餐馆' && sch2.data[0].hallName === '3号厅' && sch2.data[0].status === 1, '按影片筛选排片（明日《欢迎来龙餐馆》3号厅）', JSON.stringify(sch2.data?.[0]))
const schNone = await call('/cinema/schedules?date=2020-01-01')
ok(schNone.code === 200 && Array.isArray(schNone.data) && schNone.data.length === 0, '无排片日期返回空数组')

console.log('== 4. 地区与门店接口 ==')
const regions = await call('/cinema/regions')
ok(regions.code === 200 && regions.data.length === 36 && regions.data[0].name === '郑州' && regions.data[0].hot === true, '地区列表 36 城市且郑州（中心店）为热门', JSON.stringify(regions.data?.map((c) => c.name)))
ok(regions.data[0].districts.length === 3 && regions.data[0].districts.some((d) => d.areas.includes('二七广场')), '郑州含 3 行政区与商圈', JSON.stringify(regions.data[0].districts))
ok(['北京', '上海', '广州', '深圳', '成都', '武汉', '西安', '杭州'].every((n) => regions.data.some((c) => c.name === n)), '覆盖全国主要城市（京沪穗深蓉汉西安杭）', JSON.stringify(regions.data?.map((c) => c.name)))
const venues = await call('/cinema/venues')
ok(venues.code === 200 && venues.data.length === 44 && venues.data.every((v) => v.address && v.district && v.hallCount >= 1), '门店列表 44 家且含地址/行政区/影厅数', String(venues.data?.length))
const vZz = await call('/cinema/venues?cityCode=zhengzhou')
ok(vZz.code === 200 && vZz.data.length === 3 && vZz.data[0].name === '光屿中心店' && vZz.data.every((v) => v.cityName === '郑州'), '郑州 3 家门店且中心店排首位', JSON.stringify(vZz.data?.map((v) => v.name)))
const vSh = await call('/cinema/venues?cityCode=shanghai')
ok(vSh.code === 200 && vSh.data.length === 3 && vSh.data.every((v) => v.cityName === '上海'), '按城市筛选门店（上海 3 家）')
const vHzArea = await call('/cinema/venues?cityCode=hangzhou&area=' + encodeURIComponent('湖滨'))
ok(vHzArea.code === 200 && vHzArea.data.length === 1 && vHzArea.data[0].name === '光屿西湖店', '按城市+商圈筛选门店（杭州湖滨）')
const vDetail = await call('/cinema/venues/4')
ok(vDetail.code === 200 && vDetail.data.name === '光屿西湖店' && vDetail.data.address.includes('延安路') && vDetail.data.tags.length > 0, '门店详情含地址与设施标签', String(vDetail.data?.name))
ok((await call('/cinema/venues/9999')).code !== 200, '不存在的门店详情报错')
const halls2 = await call('/cinema/halls?venueId=2')
ok(halls2.code === 200 && halls2.data.length === 3 && halls2.data[0].id === 4, '按门店查影厅（陆家嘴 3 厅）', JSON.stringify(halls2.data?.map((h) => h.id)))
const sch2ByVenue = await call('/cinema/schedules?date=' + tm + '&venueId=2')
ok(sch2ByVenue.code === 200 && sch2ByVenue.data.length === 4 && sch2ByVenue.data.every((x) => x.venueId === 2), '按门店查排片（陆家嘴明日 4 场且带 venueId）', String(sch2ByVenue.data?.length))
ok((await call('/cinema/schedules?date=' + tm + '&venueId=9999')).code !== 200, '不存在的门店排片报错')
const mSch2 = await call('/movies/1/schedules?date=' + tm + '&venueId=2')
ok(mSch2.code === 200 && mSch2.data.every((x) => x.venueId === 2 && x.venueName === '光屿陆家嘴店'), '影片场次按门店筛选并带门店名', String(mSch2.data?.[0]?.venueName))

console.log('== 4. 我的中心概览接口 ==')
ok((await call('/user/overview')).code === 401, '未登录访问我的中心概览 → 401')
const ov = await call('/user/overview', { token: u1 })
ok(ov.code === 200 && ov.data.nickname === '影迷小王' && ov.data.levelCode === 3 && ov.data.levelName === '金卡影迷' && Number(ov.data.totalSpent) === 640, 'user1 会员等级金卡影迷、累计消费 ¥640', JSON.stringify(ov.data))
// 说明：后端 completeOrders 定时任务会把「场次已结束且已支付」的订单转为已完成，
// 若测试运行时间晚于 demo 中今日某场次，completedCount/seenCount/commentCount 会各 +1，两种状态都属正确。
ok(ov.data.orderCount === 9 && ov.data.pendingCount === 1 && (ov.data.completedCount === 5 || ov.data.completedCount === 6) && ov.data.wantCount === 2 && (ov.data.seenCount === 0 || ov.data.seenCount === 1) && (ov.data.commentCount === 4 || ov.data.commentCount === 5), 'user1 订单/片单/影评统计正确', JSON.stringify({ c: ov.data.completedCount, s: ov.data.seenCount, m: ov.data.commentCount }))
ok(ov.data.nextLevelName === '黑金影迷' && Number(ov.data.nextNeed) === 360, 'user1 升级下一等级所需消费 ¥360')
const ovNew = await call('/user/overview', { token: tok })
ok(ovNew.code === 200 && ovNew.data.levelName === '普通影迷' && Number(ovNew.data.totalSpent) === 0 && ovNew.data.orderCount === 0 && ovNew.data.wantCount === 0 && ovNew.data.seenCount === 0 && ovNew.data.commentCount === 0 && Number(ovNew.data.nextNeed) === 200, '新用户等级/统计初始值正确', JSON.stringify(ovNew.data))

/* ================= 二、浏览器 UI ================= */
console.log('== 5. 浏览器 UI ==')
const targets = await (await fetch('http://127.0.0.1:9333/json/list')).json()
const target = targets.find((t) => t.type === 'page')
const ws = new WebSocket(target.webSocketDebuggerUrl)
await new Promise((res, rej) => { ws.onopen = res; ws.onerror = rej })
let id = 0; const pend = new Map(); const pageErrors = []
ws.onmessage = (e) => {
  const m = JSON.parse(e.data)
  if (m.id && pend.has(m.id)) { const p = pend.get(m.id); pend.delete(m.id); m.error ? p.reject(new Error(m.error.message)) : p.resolve(m.result) }
  else if (m.method === 'Runtime.exceptionThrown') pageErrors.push(String(m.params?.exceptionDetails?.exception?.description || m.params?.exceptionDetails?.text || '').slice(0, 200))
}
const send = (method, params = {}) => new Promise((resolve, reject) => { const i = ++id; pend.set(i, { resolve, reject }); ws.send(JSON.stringify({ id: i, method, params })) })
const ev = async (expression) => {
  const r = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true })
  if (r.exceptionDetails) throw new Error('EVAL: ' + (r.exceptionDetails.exception?.description || r.exceptionDetails.text))
  return r.result?.value
}
const nav = async (p, wait = 1600) => { await send('Page.navigate', { url: WEB + p }); await sleep(wait) }
const shot = async (name) => { const r = await send('Page.captureScreenshot', { format: 'jpeg', quality: 85 }); fs.writeFileSync(path.join(OUT, name + '.jpg'), Buffer.from(r.data, 'base64')) }
const realClick = async (x, y) => {
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y, button: 'none' })
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x, y, button: 'left', buttons: 1, clickCount: 1 })
  await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x, y, button: 'left', buttons: 0, clickCount: 1 })
}
await send('Page.enable'); await send('Runtime.enable')
await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 1000, deviceScaleFactor: 1, mobile: false })
// 清掉上一套测试可能留下的城市/门店记忆，确保影院页从默认郑州中心店开始
await ev(`localStorage.removeItem('gy_region')`)
const u1Data = u1Login.data

// 5.1 游客详情页评价入口
await nav('/login', 800); await ev('localStorage.clear()')
await nav('/movies/5', 1700)
const guestCta = await ev(`document.querySelector('.review-cta')?.innerText || ''`)
ok(guestCta.includes('登录后写评价') && guestCta.includes('看过这部电影'), '游客在详情页能看到写评价入口（引导登录）', guestCta.replace(/\s+/g, ' ').slice(0, 60))
const guestSeenBtn = await ev(`[...document.querySelectorAll('.hero-actions .el-button')].map(b => b.innerText.trim()).join('|')`)
ok(guestSeenBtn.includes('想看') && guestSeenBtn.includes('看过'), '详情页同时提供「想看」与「看过」按钮', guestSeenBtn)

// 5.2 登录用户：标记看过并写评价（全 UI）
await ev(`localStorage.setItem('gy_member', ${JSON.stringify(JSON.stringify({ token: u1Data.token, user: u1Data.user }))})`)
await nav('/movies/5', 1800)
const openBtnText = await ev(`document.querySelector('.review-open-btn')?.innerText.trim() || ''`)
ok(openBtnText === '标记看过并评价', '未看过且未购票时按钮为「标记看过并评价」', openBtnText)
await ev(`(() => { const b = document.querySelector('.review-open-btn'); b.scrollIntoView({ block: 'center' }); b.click(); })()`)
await sleep(1300)
ok(await ev(`!!document.querySelector('.review-form')`), '点击后自动标记看过并展开评价表单')
ok(await ev(`document.querySelector('.seen-btn')?.classList.contains('is-seen') || false`), '看过按钮状态变为已看过')
await ev(`document.querySelector('.review-form').scrollIntoView({ block: 'center' })`); await sleep(350)
const starPos = await ev(`(() => { const s = document.querySelectorAll('.review-form .el-rate__item'); const r = s[s.length - 1].getBoundingClientRect(); return { x: r.left + r.width - 3, y: r.top + r.height / 2 }; })()`)
await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: starPos.x, y: starPos.y, button: 'none' }); await sleep(120)
await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: starPos.x, y: starPos.y, button: 'left', clickCount: 1 })
await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: starPos.x, y: starPos.y, button: 'left', clickCount: 1 })
await sleep(280)
ok((await ev(`document.querySelector('.review-score-preview')?.textContent.trim() || ''`)) === '10 分', '点击星星完成评分（10 分）')
await ev(`(() => { const ta = document.querySelector('.review-form textarea'); const setter = Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype, 'value').set; setter.call(ta, 'UI 标记看过评价：南京照相馆太震撼了'); ta.dispatchEvent(new Event('input', { bubbles: true })); })()`)
await sleep(250)
await ev(`document.querySelector('.review-form .el-button--primary').click()`)
await sleep(1800)
const doneText = await ev(`document.querySelector('.review-cta')?.innerText || ''`)
ok(doneText.includes('追评') && doneText.includes('最多') && !(await ev(`!!document.querySelector('.review-form')`)), '提交成功：表单收起并提示可继续写追评', doneText.replace(/\s+/g, ' ').slice(0, 70))
ok(await ev(`document.body.innerText.includes('UI 标记看过评价：南京照相馆太震撼了')`), '新评价出现在评论区')
ok(await ev(`[...document.querySelectorAll('.c-badge')].some(e => e.innerText.includes('看过'))`), '仅标记看过的评价带「看过」标签')
await shot('my-detail-reviewed')

// 5.3 我的片单：看过 Tab 与已评价
await nav('/my/watchlist?type=2', 1600)
ok((await ev(`document.querySelectorAll('.wl-tab').length`)) === 2 && (await ev(`document.querySelector('.wl-tab.active')?.innerText.trim()`)) === '看过', '片单页有想看/看过两个 Tab 且定位到看过')
const seenCards = await ev(`document.querySelectorAll('.watch-card').length`)
ok(seenCards === 1 && (await ev(`document.querySelector('.watch-card')?.innerText.includes('南京照相馆')`)) && (await ev(`document.querySelector('.watch-card')?.innerText.includes('已评价')`)), '看过片单展示 1 部并显示已评价分数', String(seenCards))
await shot('my-watchlist-seen')
await ev(`document.querySelectorAll('.wl-tab')[0].click()`); await sleep(1200)
ok((await ev(`document.querySelectorAll('.watch-card').length`)) === 2 && (await ev(`[...document.querySelectorAll('.watch-card')].some(c => c.innerText.includes('欢迎来龙餐馆'))`)), '切换到想看 Tab 展示 user1 的 2 部想看')

// 5.4 我的中心
await nav('/my', 1700)
ok((await ev(`document.querySelectorAll('.stat-card').length`)) === 5, '我的中心 5 个统计卡片')
ok((await ev(`document.querySelectorAll('.entry-card').length`)) === 6, '我的中心 6 个服务入口')
const meName = await ev(`document.querySelector('.me-name')?.innerText || ''`)
ok(meName.includes('影迷小王') && meName.includes('金卡影迷'), '我的中心展示昵称与会员等级', meName.replace(/\s+/g, ' '))
ok((await ev(`document.querySelector('.level-tip')?.innerText || ''`)).includes('360'), '我的中心展示累计消费与升级进度')
const statNums = await ev(`[...document.querySelectorAll('.stat-num')].map(e => e.innerText.trim()).join(',')`)
ok(statNums === '9,1,2,1,5', '我的中心统计同步最新数据（9,1,2,1,5）', statNums)
await shot('my-center')
const navTexts = await ev(`[...document.querySelectorAll('.nav-link')].map(e => e.innerText.trim())`)
ok(navTexts.includes('影院') && navTexts.includes('榜单') && navTexts.includes('我的票夹'), '顶部导航含影院/榜单/我的票夹', JSON.stringify(navTexts))
await ev(`document.querySelector('.user-entry').click()`); await sleep(400)
const dropTexts = await ev(`[...document.querySelectorAll('.el-dropdown-menu__item')].map(e => e.innerText.trim())`)
ok(dropTexts.includes('我的') && dropTexts.includes('我看过的') && dropTexts.includes('我的影评') && dropTexts.includes('个人设置'), '头像菜单含我的/我看过的/我的影评/个人设置', JSON.stringify(dropTexts))

// 5.5 榜单页
await nav('/boards', 1700)
ok((await ev(`document.querySelectorAll('.board-tab').length`)) === 3 && (await ev(`document.querySelector('.board-tab.active .tab-label')?.innerText.trim()`)) === '票房榜', '榜单页 3 个 Tab 且默认票房榜')
const rowCount = await ev(`document.querySelectorAll('.board-row').length`)
const firstMetric = await ev(`document.querySelector('.board-row .metric-val')?.innerText.trim() || ''`)
ok(rowCount >= 5 && firstMetric.startsWith('¥'), '票房榜列表渲染金额（¥）', firstMetric)
await ev(`document.querySelectorAll('.board-tab')[1].click()`); await sleep(1100)
ok((await ev(`document.querySelector('.board-tab.active .tab-label')?.innerText.trim()`)) === '口碑榜' && (await ev(`document.querySelector('.board-row .metric-val')?.innerText || ''`)).includes('分'), '切换到口碑榜展示评分')
await ev(`document.querySelectorAll('.board-tab')[2].click()`); await sleep(1100)
ok((await ev(`document.querySelector('.board-row .metric-val')?.innerText || ''`)).includes('人') && (await ev(`document.body.innerText.includes('流浪地球3')`)) && (await ev(`!!document.querySelector('.coming-tag')`)), '切换到期待榜展示想看人数与待映影片')
await shot('my-boards')

// 5.6 影院页
await nav('/cinemas', 1200)
for (let i = 0; i < 30; i++) {
  if ((await ev(`document.querySelectorAll('.sched-row').length`)) > 0) break
  await sleep(200)
}
ok((await ev(`document.querySelectorAll('.hall-card').length`)) === 3, '影院页展示 3 个影厅')
ok((await ev(`document.querySelectorAll('.date-tab').length`)) === 7, '影院页 7 天日期选择')
const todayRows = await ev(`document.querySelectorAll('.sched-row').length`)
ok(todayRows >= 1, '当日排片列表渲染', String(todayRows))
await ev(`document.querySelectorAll('.date-tab')[1].click()`); await sleep(1300)
for (let i = 0; i < 20; i++) {
  if ((await ev(`document.querySelectorAll('.sched-row').length`)) > 0) break
  await sleep(200)
}
const tmRows = await ev(`document.querySelectorAll('.sched-row').length`)
const firstRow = await ev(`document.querySelector('.sched-row')?.innerText.replace(/\\s+/g, ' ') || ''`)
ok(tmRows === 5 && firstRow.includes('南京照相馆') && firstRow.includes('10:30'), '切换明天展示 5 场排片且按时间排序', String(tmRows) + ' | ' + firstRow.slice(0, 60))
await shot('my-cinemas')
await ev(`document.querySelector('.sched-row .s-title').click()`); await sleep(1500)
ok((await ev('location.pathname')) === '/movies/5', '点击排片影片标题跳转详情页', await ev('location.pathname'))

// 5.6a 地区与门店（猫眼式城市/地址选择）
await ev(`localStorage.removeItem('gy_region')`)
await nav('/cinemas', 1900)
ok((await ev(`document.querySelector('.city-switch .city-name')?.innerText.trim()`)) === '郑州', '顶部城市切换显示当前城市郑州')
ok((await ev(`document.querySelectorAll('.venue-card').length`)) === 3, '郑州展示 3 家门店地址卡片')
ok((await ev(`document.querySelector('.venue-card.active')?.innerText.includes('光屿中心店')`)), '默认选中光屿中心店')
await ev(`document.querySelector('.city-switch').click()`); await sleep(500)
ok((await ev(`!!document.querySelector('.city-modal')`)) && (await ev(`document.querySelectorAll('.hot-city').length`)) === 36, '城市弹层含 36 个可选城市')
await shot('region-city-dialog')
await ev(`[...document.querySelectorAll('.hot-city')].find((b) => b.innerText.includes('杭州')).click()`); await sleep(1600)
ok((await ev(`document.querySelector('.city-switch .city-name')?.innerText.trim()`)) === '杭州', '切换城市后顶部显示杭州')
ok((await ev(`document.querySelectorAll('.venue-card').length`)) === 2, '杭州展示 2 家门店')
ok((await ev(`document.querySelector('.cinema-title')?.innerText.includes('光屿西湖店')`)), '当前门店自动切到杭州西湖店')
await shot('region-hangzhou')
await ev(`document.querySelectorAll('.venue-card')[1].click()`); await sleep(1300)
ok((await ev(`document.querySelector('.cinema-title')?.innerText.includes('光屿滨江店')`)), '点选门店地址切换当前门店')
ok((await ev(`document.querySelector('.cinema-addr')?.innerText.includes('江南大道')`)), '门店详情展示所选地址')
await shot('region-venue-switch')
// 恢复上海，避免影响后续移动端影院用例
await ev(`document.querySelector('.city-switch').click()`); await sleep(400)
await ev(`[...document.querySelectorAll('.hot-city')].find((b) => b.innerText.includes('上海')).click()`); await sleep(1400)

// 5.7 移动端窄屏
await send('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 2, mobile: true })
await nav('/boards', 1600)
ok((await ev(`document.querySelectorAll('.board-row').length`)) >= 5 && (await ev(`document.documentElement.scrollWidth <= window.innerWidth + 1`)), '移动端榜单无横向溢出')
await nav('/cinemas', 1700)
ok((await ev(`document.querySelectorAll('.hall-card').length`)) === 3 && (await ev(`document.documentElement.scrollWidth <= window.innerWidth + 1`)), '移动端影院页无横向溢出')
await nav('/my', 1600)
ok((await ev(`document.querySelectorAll('.entry-card').length`)) === 6 && (await ev(`document.documentElement.scrollWidth <= window.innerWidth + 1`)), '移动端我的中心无横向溢出')
await shot('my-mobile-center')
ok(pageErrors.length === 0, '新增页面流程无 JS 运行时错误', pageErrors.slice(0, 3).join(' || '))

console.log(`\n===== 新增用户能力验收：通过 ${pass}，失败 ${fail} =====`)
if (failures.length) console.log('失败项：\n' + failures.map((f) => ' - ' + f).join('\n'))
process.exit(fail ? 1 : 0)
