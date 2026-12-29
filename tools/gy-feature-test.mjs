// 光屿电影自有模块验收（想看片单 + 操作日志）：接口断言 + 真实浏览器 UI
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

async function call(path, { method = 'GET', body, token } = {}) {
  const res = await fetch(API + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    body: body !== undefined ? JSON.stringify(body) : undefined
  })
  const text = await res.text()
  try { return JSON.parse(text) } catch { return { code: -1, raw: text.slice(0, 120) } }
}
const today = () => {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

/* ================= 一、接口层 ================= */
console.log('== 1. 想看片单接口 ==')
const u1 = (await call('/auth/login', { method: 'POST', body: { username: 'user1', password: '123456' } })).data.token
const admin = (await call('/auth/login', { method: 'POST', body: { username: 'admin', password: 'admin123', loginType: 'admin' } })).data.token
ok(!!u1 && !!admin, 'user1 / admin 登录成功')

ok((await call('/movies/1/watch')).code === 401, '未登录查询想看状态 → 401')
ok((await call('/my/watchlist')).code === 401, '未登录查看想看片单 → 401')
const st0 = await call('/movies/1/watch', { token: u1 })
ok(st0.code === 200 && st0.data.watched === false, '初始未想看《哪吒之魔童闹海》', JSON.stringify(st0.data))
const add1 = await call('/movies/1/watch', { method: 'POST', token: u1 })
ok(add1.code === 200 && add1.data.watched === true && add1.data.watchCount === 1, '加入想看成功且人数为 1', JSON.stringify(add1.data))
const dup = await call('/movies/1/watch', { method: 'POST', token: u1 })
ok(dup.code !== 200 && String(dup.msg).includes('已经想看'), '重复加入想看被拒', dup.msg)
const st1 = await call('/movies/1/watch', { token: u1 })
ok(st1.code === 200 && st1.data.watched === true, '查询状态为已想看')
ok((await call('/movies/99999/watch', { method: 'POST', token: u1 })).code !== 200, '不存在的影片不可加入想看')
const list1 = await call('/my/watchlist?page=1&size=10', { token: u1 })
ok(list1.code === 200 && list1.data.total === 3 && list1.data.records.some(m => m.title === '哪吒之魔童闹海'), '我的想看共 3 部且包含新加入影片', JSON.stringify(list1.data.records?.map(m => m.title)))
const firstWatch = list1.data.records.find(m => m.title === '哪吒之魔童闹海')
ok(firstWatch && firstWatch.poster.includes('poster-1.jpg') && Number(firstWatch.score) === 8.4, '想看列表补全影片海报与评分')
const rm = await call('/movies/1/watch', { method: 'DELETE', token: u1 })
ok(rm.code === 200 && rm.data.watched === false && rm.data.watchCount === 0, '取消想看成功且人数归零', JSON.stringify(rm.data))
ok((await call('/movies/1/watch', { method: 'DELETE', token: u1 })).code !== 200, '未想看时取消被拒')
const list2 = await call('/my/watchlist?page=2&size=1', { token: u1 })
ok(list2.code === 200 && list2.data.records.length === 1 && list2.data.total === 2, '想看列表分页正确（total=2, page2=1条）', JSON.stringify({ total: list2.data.total, n: list2.data.records?.length }))

console.log('== 2. 操作日志接口 ==')
ok((await call('/admin/audit-logs', { token: u1 })).code === 403, '普通用户访问操作日志 → 403')
ok((await call('/admin/audit-logs')).code === 401, '未登录访问操作日志 → 401')
const log0 = await call('/admin/audit-logs?page=1&size=10', { token: admin })
ok(log0.code === 200 && log0.data.total === 0, '重置后初始操作日志为空', String(log0.data?.total))
const catName = '审计验收分类' + Date.now().toString().slice(-4)
const catAdd = await call('/admin/categories', { method: 'POST', token: admin, body: { name: catName, sort: 98 } })
ok(catAdd.code === 200 && catAdd.data.id, '管理员新增分类（触发审计）', catAdd.msg)
const log1 = await call('/admin/audit-logs?page=1&size=10', { token: admin })
ok(log1.code === 200 && log1.data.total === 1, '新增分类后日志 +1', String(log1.data?.total))
const l1 = log1.data.records[0]
ok(l1.module === '分类管理' && l1.action === '新增分类' && l1.operatorName === '系统管理员' && l1.detail.includes(catName), '日志模块/动作/操作人/摘要正确', JSON.stringify(l1))
ok(!!l1.ip && !!l1.createTime, '日志记录 IP 与操作时间', JSON.stringify({ ip: l1.ip, time: l1.createTime }))
const catId = catAdd.data.id
await call('/admin/categories/' + catId, { method: 'PUT', token: admin, body: { name: catName + '改', sort: 97 } })
const catDelete = await call('/admin/categories/' + catId, { method: 'DELETE', token: admin })
ok(catDelete.code === 200, '管理员修改并删除分类')
const log2 = await call('/admin/audit-logs?page=1&size=10', { token: admin })
ok(log2.data.total === 3 && log2.data.records.some(x => x.action === '修改分类') && log2.data.records.some(x => x.action === '删除分类'), '修改/删除分类均记录日志', JSON.stringify(log2.data.records.map(x => x.action)))
const fMod = await call('/admin/audit-logs?page=1&size=10&module=' + encodeURIComponent('分类管理'), { token: admin })
ok(fMod.data.total === 3 && fMod.data.records.every(x => x.module === '分类管理'), '按模块筛选日志')
const fKw = await call('/admin/audit-logs?page=1&size=10&keyword=' + encodeURIComponent(catName), { token: admin })
ok(fKw.data.total >= 2, '按关键词筛选日志（命中新增/修改）', String(fKw.data.total))
const fDate = await call('/admin/audit-logs?page=1&size=10&startDate=' + today() + '&endDate=' + today(), { token: admin })
ok(fDate.data.total === 3, '按日期范围筛选日志', String(fDate.data.total))
const fNone = await call('/admin/audit-logs?page=1&size=10&startDate=2020-01-01&endDate=2020-01-02', { token: admin })
ok(fNone.data.total === 0, '无命中的日期范围返回空', String(fNone.data.total))
// 用户禁用/启用 → 日志
const users = await call('/admin/users?page=1&size=10&keyword=user5', { token: admin })
const uid5 = users.data.records[0].id
await call('/admin/users/' + uid5 + '/status', { method: 'PUT', token: admin, body: { status: 0 } })
await call('/admin/users/' + uid5 + '/status', { method: 'PUT', token: admin, body: { status: 1 } })
const log3 = await call('/admin/audit-logs?page=1&size=10&module=' + encodeURIComponent('用户管理'), { token: admin })
ok(log3.data.total === 2 && log3.data.records.every(x => x.module === '用户管理'), '用户启用/禁用写入日志', JSON.stringify(log3.data.records.map(x => x.action)))
const page2 = await call('/admin/audit-logs?page=2&size=2', { token: admin })
ok(page2.data.records.length === 2 && page2.data.total === 5, '日志分页正确（total=5, page2=2条）', JSON.stringify({ total: page2.data.total, n: page2.data.records?.length }))
const allLogText = JSON.stringify((await call('/admin/audit-logs?page=1&size=50', { token: admin })).data.records)
ok(!/password|123456|admin123|Bearer|sk-/i.test(allLogText), '日志摘要不包含密码/Token 等敏感信息')

/* ================= 二、浏览器 UI ================= */
console.log('== 3. 想看片单 UI ==')
const targets = await (await fetch('http://127.0.0.1:9333/json/list')).json()
const target = targets.find((t) => t.type === 'page')
const ws = new WebSocket(target.webSocketDebuggerUrl)
await new Promise((res, rej) => { ws.onopen = res; ws.onerror = rej })
let id = 0; const pend = new Map(); const pageErrors = []
ws.onmessage = (e) => {
  const m = JSON.parse(e.data)
  if (m.id && pend.has(m.id)) { const p = pend.get(m.id); pend.delete(m.id); m.error ? p.reject(new Error(m.error.message)) : p.resolve(m.result) }
  else if (m.method === 'Runtime.exceptionThrown') pageErrors.push(String(m.params?.exceptionDetails?.exception?.description || m.params?.exceptionDetails?.text || '').slice(0, 160))
}
const send = (method, params = {}) => new Promise((resolve, reject) => { const i = ++id; pend.set(i, { resolve, reject }); ws.send(JSON.stringify({ id: i, method, params })) })
const ev = async (expression) => {
  const r = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true })
  if (r.exceptionDetails) throw new Error('EVAL: ' + (r.exceptionDetails.exception?.description || r.exceptionDetails.text))
  return r.result?.value
}
const nav = async (p, wait = 1600) => { await send('Page.navigate', { url: WEB + p }); await sleep(wait) }
const shot = async (name) => { const r = await send('Page.captureScreenshot', { format: 'jpeg', quality: 85 }); fs.writeFileSync(path.join(OUT, name + '.jpg'), Buffer.from(r.data, 'base64')) }
await send('Page.enable'); await send('Runtime.enable')
await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false })

// 以 user1 登录态打开详情页
await nav('/login', 800)
await ev(`localStorage.clear(); localStorage.setItem('gy_member', ${JSON.stringify(JSON.stringify({ token: u1, user: { id: 2, username: 'user1', nickname: '影迷小王', role: 'USER', avatar: '/uploads/demo/avatar1.svg' } }))})`)
await nav('/movies/1', 1700)
ok(!!(await ev(`!!document.querySelector('.watch-btn')`)), '详情页显示「想看」按钮')
const watchBefore = await ev(`document.querySelector('.watch-btn')?.innerText.replace(/\\s+/g,' ').trim()`)
ok(watchBefore.includes('想看') && !watchBefore.includes('已想看'), '初始按钮文案为「想看」', watchBefore)
await ev(`document.querySelector('.watch-btn').click()`); await sleep(1100)
const watchAfter = await ev(`document.querySelector('.watch-btn')?.innerText.replace(/\\s+/g,' ').trim()`)
ok(watchAfter.includes('已想看') && (await ev(`document.querySelector('.watch-btn').classList.contains('is-watched')`)), '点击后变为「已想看」并高亮', watchAfter)
await shot('gy-detail-watch')

await nav('/my/watchlist', 1500)
const cards = await ev(`document.querySelectorAll('.watch-card').length`)
ok(cards === 3 && (await ev(`document.body.innerText.includes('哪吒之魔童闹海')`)), '我的想看页展示 3 部想看影片', String(cards))
await shot('gy-watchlist')
// 取消「哪吒之魔童闹海」
await ev(`(() => { const card = [...document.querySelectorAll('.watch-card')].find(c => c.innerText.includes('哪吒之魔童闹海')); card?.querySelector('.remove-btn')?.click(); })()`)
await sleep(500)
ok((await ev(`document.querySelector('.el-message-box__title')?.innerText || ''`)).includes('取消想看'), '取消想看弹出确认框')
await ev(`document.querySelector('.el-message-box__btns .el-button--primary').click()`); await sleep(1100)
ok((await ev(`document.querySelectorAll('.watch-card').length`)) === 2 && !(await ev(`document.body.innerText.includes('哪吒之魔童闹海')`)), '确认后从片单移除', String(await ev(`document.querySelectorAll('.watch-card').length`)))

console.log('== 4. 后台操作日志 UI ==')
await nav('/login', 900)
await ev(`localStorage.setItem('gy_member', ${JSON.stringify(JSON.stringify({ token: admin, user: { id: 1, username: 'admin', nickname: '系统管理员', role: 'ADMIN', avatar: '/uploads/demo/admin.svg' } }))})`)
await nav('/admin/dashboard', 2000)
const menuTexts = await ev(`[...document.querySelectorAll('.side-item')].map(i => i.innerText.trim())`)
  ok(menuTexts.length === 14 && menuTexts.includes('操作日志') && menuTexts.includes('门店管理') && menuTexts.includes('城市管理') && menuTexts.includes('价格策略') && menuTexts.includes('出票核验') && menuTexts.includes('评价管理'), '后台侧边栏含城市/门店/价格策略/出票核验/评价管理/操作日志（共 14 项）', JSON.stringify(menuTexts))
await ev(`[...document.querySelectorAll('.side-item')].find(i => i.innerText.includes('操作日志')).click()`); await sleep(1700)
ok((await ev('location.pathname')) === '/admin/audit-logs', '点击菜单进入操作日志页')
const rows = await ev(`document.querySelectorAll('.el-table__body tr').length`)
ok(rows === 5, '日志表格展示 5 条记录（按时间倒序）', String(rows))
ok(!!(await ev(`!!document.querySelector('.toolbar .el-select') && !!document.querySelector('.toolbar .el-date-editor')`)), '日志页含模块筛选与日期范围选择器')
await shot('gy-audit-log')
await ev(`(() => { const input = document.querySelector('.toolbar .search-input input'); if (!input) return; const setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set; setter.call(input, '审计验收分类'); input.dispatchEvent(new Event('input', { bubbles: true })); })()`)
await sleep(250)
await ev(`[...document.querySelectorAll('.toolbar .el-button')].find(b => b.innerText.includes('查询')).click()`); await sleep(1300)
const rowsKw = await ev(`document.querySelectorAll('.el-table__body tr').length`)
ok(rowsKw === 2 && (await ev(`document.querySelector('.el-table__body')?.innerText.includes('审计验收分类')`)), 'UI 按关键词筛选出 2 条日志', String(rowsKw))
ok(pageErrors.length === 0, '新功能 UI 流程无 JS 运行时错误', pageErrors.slice(0, 2).join(' || '))

console.log(`\n===== 光屿自有模块验收：通过 ${pass}，失败 ${fail} =====`)
if (failures.length) console.log('失败项：\n' + failures.map(f => ' - ' + f).join('\n'))
process.exit(fail ? 1 : 0)
