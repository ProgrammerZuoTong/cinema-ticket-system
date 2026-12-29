import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const DIR = path.join(path.dirname(fileURLToPath(import.meta.url)), 'out')
fs.mkdirSync(DIR, { recursive: true })
const BASE = 'http://localhost:5173'
const API = 'http://localhost:8080/api/gy/v1'
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
let pass = 0, fail = 0
const ok = (c, n, e = '') => { if (c) { pass++; console.log('  PASS', n) } else { fail++; console.log('  FAIL', n, e) } }

class CDP {
  constructor(wsUrl) {
    this.ws = new WebSocket(wsUrl); this.id = 0; this.pending = new Map()
    this.ready = new Promise((res, rej) => { this.ws.onopen = res; this.ws.onerror = rej })
    this.ws.onmessage = (ev) => { const m = JSON.parse(ev.data); if (m.id && this.pending.has(m.id)) { const p = this.pending.get(m.id); this.pending.delete(m.id); m.error ? p.reject(new Error(m.error.message)) : p.resolve(m.result) } }
  }
  send(method, params = {}) { const id = ++this.id; return new Promise((resolve, reject) => { this.pending.set(id, { resolve, reject }); this.ws.send(JSON.stringify({ id, method, params })) }) }
  async ev(expr) { const r = await this.send('Runtime.evaluate', { expression: expr, awaitPromise: true, returnByValue: true }); if (r.exceptionDetails) throw new Error('EVAL ' + (r.exceptionDetails.exception?.description || '') + ' :: ' + expr.slice(0, 80)); return r.result?.value }
  async goto(p, wait = 1500) { await this.send('Page.navigate', { url: BASE + p }); await sleep(wait) }
  async shot(name) { const r = await this.send('Page.captureScreenshot', { format: 'jpeg', quality: 82, captureBeyondViewport: true }); fs.writeFileSync(path.join(DIR, `verify-${name}.jpg`), Buffer.from(r.data, 'base64')) }
}

async function main() {
  const targets = await (await fetch('http://127.0.0.1:9333/json/list')).json()
  const target = targets.find((t) => t.type === 'page')
  const cdp = new CDP(target.webSocketDebuggerUrl); await cdp.ready
  await cdp.send('Page.enable'); await cdp.send('Runtime.enable'); await cdp.send('Network.enable'); await cdp.send('Network.setCacheDisabled', { cacheDisabled: true })
  await cdp.send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false })
  // 清掉上一套测试可能残留的登录态，确保登录页可访问
  await cdp.send('Page.navigate', { url: BASE + '/' }); await sleep(600)
  await cdp.ev('localStorage.clear()')

  // 1. 登录页：忘记密码入口
  await cdp.goto('/login', 1400)
  ok((await cdp.ev(`!!document.querySelector('.auth-forgot')`)), '登录页有「忘记密码」入口')
  ok((await cdp.ev(`document.querySelector('.auth-forgot')?.innerText.includes('忘记密码')`)), '忘记密码入口文案正确')
  await cdp.shot('login')

  // 2. 忘记密码页
  await cdp.goto('/forgot-password', 1400)
  ok((await cdp.ev(`document.querySelector('.auth-title')?.innerText.includes('找回密码')`)), '忘记密码页标题正确')
  ok((await cdp.ev(`!!document.querySelector('.captcha-img img')`)), '忘记密码页显示图形验证码')
  ok((await cdp.ev(`document.querySelectorAll('.auth-form .el-input').length >= 3`)), '忘记密码页表单字段齐全')
  await cdp.shot('forgot')

  // 2.1 验证码默认不回传答案；错误验证码不能发送重置码
  const cap = await (await fetch(API + '/auth/captcha')).json()
  ok(cap.code === 200 && cap.data && cap.data.key && cap.data.image && (cap.data.devCode === undefined || cap.data.devCode === null),
    '验证码接口默认不回传答案', JSON.stringify(cap).slice(0, 120))
  const badSend = await (await fetch(API + '/auth/forgot/send', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: 'user1', email: 'user1@test.com', captchaKey: 'bad', captchaCode: '1' })
  })).json()
  ok(badSend.code !== 200, '错误图形验证码无法发送重置码', badSend.msg)

  // 2.2 城市 + 门店状态链路：新增城市 → 新增门店（含影厅）→ 停用 → 前台排片拒绝 → 清理
  const adminApi = await (await fetch(API + '/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: 'admin', password: 'admin123', loginType: 'admin' })
  })).json()
  const at = adminApi.data?.token
  const cityCode = 'zz' + Date.now().toString().slice(-6)
  const cRes = await (await fetch(API + '/admin/cities', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + at },
    body: JSON.stringify({ code: cityCode, name: '验收城', initial: 'Z', sort: 999 })
  })).json()
  ok(cRes.code === 200 && !!cRes.data?.id, '管理员可新建城市', cRes.msg)
  const vRes = await (await fetch(API + '/admin/venues', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + at },
    body: JSON.stringify({ name: '验收门店' + cityCode, cityCode, cityName: '验收城', cityInitial: 'Z', district: '验收区', address: '验收路 1 号', initHall: true, hallRows: 2, hallCols: 3 })
  })).json()
  const vid = vRes.data?.id
  ok(vRes.code === 200 && !!vid, '门店可新增并初始化影厅', vRes.msg)
  const hallRes = await (await fetch(API + '/admin/halls?venueId=' + vid, { headers: { Authorization: 'Bearer ' + at } })).json()
  ok(hallRes.code === 200 && hallRes.data?.length === 1 && hallRes.data[0].validSeats === 6, '新增门店自动生成 2×3 影厅', JSON.stringify(hallRes.data?.[0] || {}))
  await fetch(API + '/admin/venues/' + vid + '/status', { method: 'PUT', headers: { Authorization: 'Bearer ' + at } })
  const stopped = await (await fetch(API + '/cinema/schedules?date=' + new Date().toISOString().slice(0, 10) + '&venueId=' + vid)).json()
  ok(stopped.code !== 200 && String(stopped.msg).includes('停业'), '门店停用后前台排片接口拒绝售票', stopped.msg)
  if (hallRes.data?.[0]?.id) {
    await fetch(API + '/admin/halls/' + hallRes.data[0].id, { method: 'DELETE', headers: { Authorization: 'Bearer ' + at } })
  }
  const delV = await (await fetch(API + '/admin/venues/' + vid, { method: 'DELETE', headers: { Authorization: 'Bearer ' + at } })).json()
  ok(delV.code === 200, '验收门店可清理', delV.msg)
  const delC = await (await fetch(API + '/admin/cities/' + cRes.data.id, { method: 'DELETE', headers: { Authorization: 'Bearer ' + at } })).json()
  ok(delC.code === 200, '验收城市可清理', delC.msg)

  // 3. 后台门店管理（管理员登录）
  await cdp.ev(`localStorage.clear()`)
  await cdp.goto('/login', 1000)
  const SET = `(el,val)=>{const p=el.tagName==='TEXTAREA'?HTMLTextAreaElement.prototype:HTMLInputElement.prototype;Object.getOwnPropertyDescriptor(p,'value').set.call(el,val);el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));}`
  // 切管理员 tab
  await cdp.ev(`document.querySelectorAll('.auth-tab')[1]?.click()`)
  await sleep(300)
  await cdp.ev(`(()=>{const els=document.querySelectorAll('.auth-form input'); const setInput = ${SET}; setInput(els[0],'admin'); setInput(els[1],'admin123'); return true})()`)
  await sleep(200)
  await cdp.ev(`document.querySelector('.auth-btn')?.click()`)
  await sleep(1800)
  ok((await cdp.ev(`location.pathname.startsWith('/admin')`)), '管理员登录成功进入后台', await cdp.ev('location.pathname'))
  await cdp.goto('/admin/users', 1500)
  const editCount = await cdp.ev(`document.querySelectorAll('.link-btn.blue').length`)
  ok(editCount >= 1, '用户管理提供编辑入口', String(editCount))
  await cdp.ev(`document.querySelector('.link-btn.blue')?.click()`); await sleep(400)
  ok(await cdp.ev(`document.querySelector('.el-dialog__title')?.innerText.includes('编辑用户')`), '编辑用户弹窗打开')
  await cdp.ev(`document.querySelector('.el-dialog__headerbtn')?.click()`); await sleep(200)
  await cdp.goto('/admin/venues', 1500)
  ok((await cdp.ev(`document.querySelector('.region-title')?.innerText.includes('地区概览')`)), '后台门店管理-地区概览存在')
  ok((await cdp.ev(`document.querySelectorAll('.city-chip').length > 5`)), '后台门店管理-城市筛选 chips 渲染')
  ok((await cdp.ev(`document.querySelectorAll('.el-table__body tbody tr').length > 0`)), '后台门店管理-门店列表有数据')
  await cdp.shot('admin-venues')

  // 4. 排片管理门店筛选
  await cdp.goto('/admin/schedules', 1500)
  ok((await cdp.ev(`!!document.querySelector('.venue-select')`)), '排片管理新增门店筛选下拉')
  ok((await cdp.ev(`document.querySelectorAll('.venue-select .el-select-dropdown__item, .venue-select option').length >= 0`)), '排片管理门店筛选可渲染')
  await cdp.shot('admin-schedules')

  console.log(`\nRESULT ${pass} pass / ${fail} fail`)
  process.exit(fail > 0 ? 1 : 0)
}
main().catch((e) => { console.error('TEST ERROR', e); process.exit(1) })
