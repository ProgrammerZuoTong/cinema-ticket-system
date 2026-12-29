// 新增能力验收：电子票/二维码/闸机核验、分区与特殊座位定价、管理员评价管理
// 运行前提：后端 8080、前端 5173、无头 Edge 9333 已启动，且刚导入 db/demo.sql
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const OUT = path.join(path.dirname(fileURLToPath(import.meta.url)), 'out')
fs.mkdirSync(OUT, { recursive: true })
const WEB = 'http://localhost:5173'
const API = 'http://localhost:8080/api/gy/v1'
let pass = 0, fail = 0
const ok = (cond, name, extra = '') => { if (cond) { pass++; console.log('  PASS', name) } else { fail++; console.log('  FAIL', name, extra) } }
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

async function call(p, { method = 'GET', body, token } = {}) {
  const res = await fetch(API + p, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    body: body !== undefined ? JSON.stringify(body) : undefined
  })
  const text = await res.text()
  try { return JSON.parse(text) } catch { return { code: -1, raw: text } }
}
const login = async (username, password, loginType = 'user') =>
  (await call('/auth/login', { method: 'POST', body: { username, password, loginType } })).data

const admin = await login('admin', 'admin123', 'admin')
const u1 = await login('user1', '123456')
const u2 = await login('user2', '123456')
const at = admin.token
const tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 10)

console.log('== 1. 价格策略 ==')
const pr = await call('/admin/pricing', { token: at })
ok(pr.code === 200 && pr.data.middleRatio !== undefined && pr.data.enabled === 1, '读取默认价格策略', JSON.stringify(pr.data))
const prUp = await call('/admin/pricing', { method: 'PUT', token: at, body: { ...pr.data, coupleRatio: 1.5, vipRatio: 1.4 } })
ok(prUp.code === 200 && Number(prUp.data.coupleRatio) === 1.5, '保存价格策略（情侣/VIP 系数）', prUp.msg)
ok((await call('/admin/pricing', { method: 'PUT', token: at, body: { middleRatio: 9 } })).code !== 200, '非法系数被拒')
ok((await call('/admin/pricing')).code === 401, '未登录不可改价格策略')

console.log('== 2. 分区与特殊座位价格 ==')
const sc = (await call('/movies/2/schedules?date=' + tomorrow)).data[0]
const map = await call('/orders/seat-map/' + sc.id, { token: u1.token })
const seats = map.data.seats.filter((s) => s.status === 0 && s.seatType !== 0)
ok(seats.every((s) => Number(s.price) > 0), '座位图返回每个座位单价', JSON.stringify(seats.slice(0, 2)))
const zones = [...new Set(seats.map((s) => s.zone))]
ok(zones.length >= 2, '座位图包含不同价格分区', JSON.stringify(zones))
const front = seats.find((s) => s.zone === 'front')
const middle = seats.find((s) => s.zone === 'middle' && s.seatType === 1)
ok(front && middle && Number(front.price) < Number(middle.price), '前排价格低于中排（默认策略）', `${front?.price}/${middle?.price}`)
const vip = seats.find((s) => s.seatType === 3)
ok(!vip || Number(vip.price) > Number(middle.price), 'VIP 座位价格高于普通中排')

console.log('== 3. 下单金额按座位单价合计 ==')
const picked = seats.slice(0, 2)
const expected = picked.reduce((a, s) => a + Number(s.price), 0)
const ord = await call('/orders', { method: 'POST', token: u1.token, body: { scheduleId: sc.id, seatIds: picked.map((s) => s.id) } })
ok(ord.code === 200 && Math.abs(Number(ord.data.totalAmount) - expected) < 0.01, '订单总价等于所选座位单价之和', `${ord.data.totalAmount} vs ${expected}`)
const paid = await call('/payments/pay', { method: 'POST', token: u1.token, body: { orderNo: ord.data.orderNo, payMethod: 'ALIPAY' } })
ok(paid.code === 200 && paid.data.status === 1, '支付成功', paid.msg)

console.log('== 4. 出票 / 二维码 / 闸机核验 ==')
const t1 = await call('/orders/' + ord.data.orderNo + '/ticket', { method: 'POST', token: u1.token })
ok(t1.code === 200 && t1.data.ticketNo && t1.data.qrImage.startsWith('data:image/png;base64,'), '出票返回二维码图片', t1.msg)
ok(t1.data.qrContent.includes('token=') && t1.data.qrContent.includes('/ticket'), '二维码内容链接到票据页并含令牌', t1.data.qrContent)
const t2 = await call('/orders/' + ord.data.orderNo + '/ticket', { method: 'POST', token: u1.token })
ok(t2.code === 200 && t2.data.ticketNo === t1.data.ticketNo, '重复出票幂等，不重复生成')
ok((await call('/orders/' + ord.data.orderNo + '/ticket', { token: u2.token })).code !== 200, '他人不可查看该订单票据')
const token = new URL(t1.data.qrContent).searchParams.get('token')
ok((await call('/tickets/view?token=' + token)).code === 200, '扫码链接可公开查看票据')
const v1 = await call('/admin/tickets/verify', { method: 'POST', token: at, body: { code: t1.data.qrContent } })
ok(v1.code === 200 && v1.data.status === 1 && String(v1.data.message).includes('核验成功'), '闸机核验成功', v1.data.message)
const v2 = await call('/admin/tickets/verify', { method: 'POST', token: at, body: { code: t1.data.ticketNo } })
ok(v2.code !== 200 && String(v2.msg).includes('核验过'), '重复核验被拒绝（禁止重复入场）', v2.msg)
const refundVerified = await call('/orders/' + ord.data.orderNo + '/refund', { method: 'POST', token: u1.token })
ok(refundVerified.code !== 200 && String(refundVerified.msg).includes('已核验'), '已核验电子票不可退票', refundVerified.msg)
ok((await call('/admin/tickets?page=1&size=5', { token: at })).data.total >= 1, '后台票据列表可查询')

console.log('== 5. 退款后票据作废 ==')
let sc2 = null
for (const mid of [5, 6, 7, 2, 1]) {
  const list = (await call(`/movies/${mid}/schedules?date=${tomorrow}`)).data || []
  if (list.length) { sc2 = list[0]; break }
}
const map2 = await call('/orders/seat-map/' + sc2.id, { token: u1.token })
const seat2 = map2.data.seats.find((s) => s.status === 0 && s.seatType !== 0)
const ord2 = await call('/orders', { method: 'POST', token: u1.token, body: { scheduleId: sc2.id, seatIds: [seat2.id] } })
await call('/payments/pay', { method: 'POST', token: u1.token, body: { orderNo: ord2.data.orderNo, payMethod: 'ALIPAY' } })
const t3 = await call('/orders/' + ord2.data.orderNo + '/ticket', { method: 'POST', token: u1.token })
await call('/orders/' + ord2.data.orderNo + '/refund', { method: 'POST', token: u1.token })
const t3After = await call('/orders/' + ord2.data.orderNo + '/ticket', { token: u1.token })
ok(t3.code === 200 && t3After.data.status === 2, '退票后电子票自动作废', JSON.stringify(t3After.data?.status))

console.log('== 6. 管理员评价测试权限与评价管理 ==')
const cfg0 = await call('/admin/comments/config', { token: at })
ok(cfg0.code === 200 && cfg0.data.maxPerMovie >= 1, '读取评价规则（每人每片最多次数）', JSON.stringify(cfg0.data))
const cfgUp = await call('/admin/comments/config', { method: 'PUT', token: at, body: { maxPerMovie: 2 } })
ok(cfgUp.code === 200 && cfgUp.data.maxPerMovie === 2, '后台可配置每人每片最多评价次数', cfgUp.msg)
ok((await call('/admin/comments/config', { method: 'PUT', token: at, body: { maxPerMovie: 0 } })).code !== 200, '非法评价次数被拒')
const stateAdmin = await call('/movies/3/watch', { token: at })
ok(stateAdmin.code === 200 && stateAdmin.data.canComment === true, '管理员在影片详情可直接写评价（用于测试）', JSON.stringify(stateAdmin.data))
const cAdmin = await call('/movies/3/comments', { method: 'POST', token: at, body: { rating: 9, content: '管理员测试评价' } })
ok(cAdmin.code === 200 && cAdmin.data.id, '管理员无需购票/标记也能发布评价', cAdmin.msg)
const cAdmin2 = await call('/movies/3/comments', { method: 'POST', token: at, body: { rating: 8, content: '管理员第二条追评' } })
ok(cAdmin2.code === 200 && cAdmin2.data.id, '允许追评：同一影片可发布第二条', cAdmin2.msg)
const cAdmin3 = await call('/movies/3/comments', { method: 'POST', token: at, body: { rating: 7, content: '管理员第三条应被拒' } })
ok(cAdmin3.code !== 200 && String(cAdmin3.msg).includes('最多'), '达到配置上限后拒绝继续评价', cAdmin3.msg)
const stateFull = await call('/movies/3/watch', { token: at })
ok(stateFull.data.commentCount === 2 && stateFull.data.commentMax === 2 && stateFull.data.canComment === false, '已评价条数与上限同步到前台', JSON.stringify({ c: stateFull.data.commentCount, m: stateFull.data.commentMax, can: stateFull.data.canComment }))
const cUser = await call('/movies/3/comments', { method: 'POST', token: u2.token, body: { rating: 8, content: '普通用户评价' } })
ok(cUser.code !== 200, '普通用户未购票/未看过仍不可评价', cUser.msg)
const edit = await call('/admin/comments/' + cAdmin.data.id, { method: 'PUT', token: at, body: { rating: 7.5, content: '管理员测试评价-修改' } })
ok(edit.code === 200 && Number(edit.data.rating) === 7.5 && edit.data.content.includes('修改'), '后台可编辑评价评分与内容')
ok((await call('/admin/comments/' + cAdmin.data.id + '/status', { method: 'PUT', token: at, body: { status: 0 } })).code === 200, '后台可隐藏评价')
ok((await call('/admin/comments/' + cAdmin.data.id + '/status', { method: 'PUT', token: at, body: { status: 1 } })).code === 200, '后台可恢复显示评价')
ok((await call('/admin/comments/' + cAdmin.data.id, { method: 'DELETE', token: at })).code === 200, '后台可删除评价')
const stateAfterDel = await call('/movies/3/watch', { token: at })
ok(stateAfterDel.data.commentCount === 1 && stateAfterDel.data.canComment === true, '删除一条后可继续评价（未达上限）', JSON.stringify(stateAfterDel.data))
ok((await call('/admin/comments/config', { method: 'PUT', token: at, body: { maxPerMovie: 3 } })).code === 200, '评价规则可恢复默认')

/* ================= UI ================= */
console.log('== 7. 浏览器 UI ==')
const targets = await (await fetch('http://127.0.0.1:9333/json/list')).json()
const target = targets.find((t) => t.type === 'page')
const ws = new WebSocket(target.webSocketDebuggerUrl)
await new Promise((res, rej) => { ws.onopen = res; ws.onerror = rej })
let id = 0; const pend = new Map(); const pageErrors = []
ws.onmessage = (e) => {
  const m = JSON.parse(e.data)
  if (m.id && pend.has(m.id)) { const p = pend.get(m.id); pend.delete(m.id); m.error ? p.reject(new Error(m.error.message)) : p.resolve(m.result) }
  else if (m.method === 'Runtime.exceptionThrown') pageErrors.push(String(m.params?.exceptionDetails?.text || 'ex').slice(0, 160))
}
const send = (method, params = {}) => new Promise((resolve, reject) => { const i = ++id; pend.set(i, { resolve, reject }); ws.send(JSON.stringify({ id: i, method, params })) })
const ev = async (expression) => {
  const r = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true })
  if (r.exceptionDetails) throw new Error('EVAL: ' + (r.exceptionDetails.exception?.description || r.exceptionDetails.text))
  return r.result?.value
}
const nav = async (p, wait = 1600) => { await send('Page.navigate', { url: WEB + p }); await sleep(wait) }
await send('Page.enable'); await send('Runtime.enable')
await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 950, deviceScaleFactor: 1, mobile: false })
await nav('/', 900)
await ev('localStorage.clear()')

// 管理员登录后检查菜单与三个新页面
await nav('/login', 1200)
await ev(`document.querySelectorAll('.auth-tab')[1]?.click()`); await sleep(300)
const SET = `(el,val)=>{const p=el.tagName==='TEXTAREA'?HTMLTextAreaElement.prototype:HTMLInputElement.prototype;Object.getOwnPropertyDescriptor(p,'value').set.call(el,val);el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));}`
await ev(`(()=>{const els=document.querySelectorAll('.auth-form input');const set=${SET};set(els[0],'admin');set(els[1],'admin123');return true})()`)
await sleep(200); await ev(`document.querySelector('.auth-btn')?.click()`); await sleep(1600)
const menus = await ev(`[...document.querySelectorAll('.side-item .side-text')].map(e=>e.innerText.trim())`)
ok(Array.isArray(menus) && menus.includes('价格策略') && menus.includes('出票核验') && menus.includes('评价管理'), '后台侧栏含三个新菜单', JSON.stringify(menus))
await nav('/admin/pricing', 1400)
ok(await ev(`document.querySelectorAll('.pricing-form .el-input-number').length >= 6`), '价格策略页表单渲染')
await nav('/admin/tickets', 1400)
ok(await ev(`!!document.querySelector('.gate-row .el-input')`), '出票核验页含扫码/票号输入框')
await nav('/admin/comments', 1400)
ok(await ev(`document.querySelectorAll('.el-table__body tbody tr').length > 0`), '评价管理页有数据')

// 用户票夹出票弹窗
await ev('localStorage.clear()'); await nav('/login', 1200)
await ev(`(()=>{const els=document.querySelectorAll('.auth-form input');const set=${SET};set(els[0],'user1');set(els[1],'123456');return true})()`)
await sleep(150); await ev(`document.querySelector('.auth-btn')?.click()`); await sleep(1500)
await nav('/my/orders?status=1', 1500)
const ticketBtn = await ev(`[...document.querySelectorAll('.o-actions .el-button')].some(b=>b.innerText.includes('电子票'))`)
ok(!!ticketBtn, '已支付订单出现「出票/电子票」按钮')
await ev(`[...document.querySelectorAll('.o-actions .el-button')].find(b=>b.innerText.includes('电子票'))?.click()`)
await sleep(900)
const qr = await ev(`document.querySelector('.tk-qr')?.getAttribute('src') || ''`)
ok(qr.startsWith('data:image/png;base64,'), '电子票弹窗显示二维码', qr.slice(0, 24))
ok(pageErrors.length === 0, '新功能 UI 流程无 JS 运行时错误', pageErrors.join(' | '))

console.log(`\n===== 新功能验收：通过 ${pass}，失败 ${fail} =====`)
process.exit(fail ? 1 : 0)
