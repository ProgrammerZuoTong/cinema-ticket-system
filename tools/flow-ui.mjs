// UI 端到端流程测试：真实浏览器点击（无头 Edge + CDP）
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

// 截图输出到 tools/out；需先启动无头 Edge（--remote-debugging-port=9333）
const OUT = path.join(path.dirname(fileURLToPath(import.meta.url)), 'out')
fs.mkdirSync(OUT, { recursive: true })
const BASE = 'http://localhost:5173'
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
let pass = 0, fail = 0
const ok = (cond, name, extra = '') => { if (!cond) { fail++; console.log('  FAIL', name, extra) } else { pass++; console.log('  PASS', name) } }

class CDP {
  constructor(wsUrl) {
    this.ws = new WebSocket(wsUrl); this.id = 0; this.pending = new Map()
    this.ready = new Promise((res, rej) => { this.ws.onopen = res; this.ws.onerror = rej })
    this.ws.onmessage = (ev) => { const m = JSON.parse(ev.data); if (m.id && this.pending.has(m.id)) { const p = this.pending.get(m.id); this.pending.delete(m.id); m.error ? p.reject(new Error(m.error.message)) : p.resolve(m.result) } }
  }
  send(method, params = {}) { const id = ++this.id; return new Promise((resolve, reject) => { this.pending.set(id, { resolve, reject }); this.ws.send(JSON.stringify({ id, method, params })) }) }
  async ev(expr) { const r = await this.send('Runtime.evaluate', { expression: expr, awaitPromise: true, returnByValue: true }); if (r.exceptionDetails) throw new Error('EVAL: ' + (r.exceptionDetails.exception?.description || r.exceptionDetails.text) + ' :: ' + expr.slice(0, 100)); return r.result?.value }
  async goto(path, wait = 1500) { await this.send('Page.navigate', { url: BASE + path }); await sleep(wait) }
  async shot(name) { const r = await this.send('Page.captureScreenshot', { format: 'jpeg', quality: 80 }); fs.writeFileSync(path.join(OUT, `flow-${name}.jpg`), Buffer.from(r.data, 'base64')) }
}

const SET_INPUT = `(el, val) => { const proto = el.tagName === 'TEXTAREA' ? window.HTMLTextAreaElement.prototype : window.HTMLInputElement.prototype; Object.getOwnPropertyDescriptor(proto, 'value').set.call(el, val); el.dispatchEvent(new Event('input', { bubbles: true })); el.dispatchEvent(new Event('change', { bubbles: true })); }`

async function main() {
  const targets = await (await fetch('http://127.0.0.1:9333/json/list')).json()
  const target = targets.find((t) => t.type === 'page')
  const cdp = new CDP(target.webSocketDebuggerUrl); await cdp.ready
  await cdp.send('Page.enable'); await cdp.send('Network.enable'); await cdp.send('Network.setCacheDisabled', { cacheDisabled: true }); await cdp.send('Runtime.enable')
  await cdp.send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false })

  // 1. 未登录访问受保护页 → 跳登录
  await cdp.goto('/login', 900)
  await cdp.ev(`localStorage.clear()`)
  await cdp.goto('/my/orders', 1200)
  ok((await cdp.ev('location.pathname')) === '/login', '未登录访问我的订单 → 重定向到登录页', await cdp.ev('location.href'))
  ok((await cdp.ev('location.search')).includes('redirect'), '登录链接携带 redirect 参数')

  // 2. 登录页（用户登录）
  const loginRes = await cdp.ev(`(async () => {
    const setInput = ${SET_INPUT};
    const inputs = document.querySelectorAll('.auth-form input');
    if (inputs.length < 2) return 'no-inputs';
    setInput(inputs[0], 'user1'); setInput(inputs[1], '123456');
    await new Promise(r => setTimeout(r, 150));
    document.querySelector('.auth-btn').click();
    await new Promise(r => setTimeout(r, 1500));
    return location.pathname + location.search;
  })()`)
  ok(String(loginRes).startsWith('/my/orders'), '用户登录成功并回跳到 /my/orders', loginRes)
  await sleep(900)
  ok((await cdp.ev(`!!document.querySelector('.user-entry .user-name')`)) && (await cdp.ev(`document.querySelector('.user-entry .user-name').textContent`)) === '影迷小王', '导航栏显示登录用户昵称')
  ok((await cdp.ev(`document.querySelectorAll('.order-card').length`)) >= 5, '我的订单列表渲染', String(await cdp.ev(`document.querySelectorAll('.order-card').length`)))

  // 3. Tab 切换：已完成
  await cdp.ev(`[...document.querySelectorAll('.tab-btn')].find(b => b.textContent.trim() === '已完成').click()`)
  await sleep(900)
  const completedActive = await cdp.ev(`document.querySelector('.tab-btn.active')?.textContent.trim()`)
  ok(completedActive === '已完成', '订单状态 Tab 切换', completedActive)
  await cdp.goto('/my/orders?status=0', 1000)
  ok((await cdp.ev(`document.querySelectorAll('.order-card').length`)) >= 1 && (await cdp.ev(`!!document.querySelector('.remain-tip')`)), '待支付 Tab 显示倒计时提示')

  // 4. 选座购票 → 选座页
  const today = new Date()
  const ymd = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`
  await cdp.goto('/movies/2', 1800)
  ok((await cdp.ev(`document.querySelector('.hero-title')?.textContent`)) === '欢迎来龙餐馆', '电影详情页标题正确')
  ok((await cdp.ev(`document.querySelector('.big-score')?.textContent`)) === '8.7', '电影详情页评分 8.7')
  ok((await cdp.ev(`document.querySelectorAll('.date-tabs .date-tab').length`)) === 7, '详情页显示 7 天日期 Tab')
  // 切换到“明天”的场次，保证距开场超过 30 分钟（可退票），让流程在任意时刻都稳定
  await cdp.ev(`document.querySelectorAll('.date-tabs .date-tab')[1].click()`)
  await sleep(1000)
  ok((await cdp.ev(`document.querySelectorAll('.date-tab')[1].classList.contains('active')`)) && (await cdp.ev(`document.querySelectorAll('.show-card').length`)) >= 1, '日期 Tab 切换后加载明日场次', String(await cdp.ev(`document.querySelectorAll('.show-card').length`)))
  await cdp.ev(`document.querySelector('.show-btn').click()`)
  await sleep(1800)
  ok((await cdp.ev('location.pathname')).startsWith('/seats/'), '点击选座购票跳转选座页', await cdp.ev('location.pathname'))
  await cdp.shot('seats')
  ok((await cdp.ev(`document.querySelectorAll('.seat.is-available').length`)) > 10, '座位图渲染可选座位')
  const pickRes = await cdp.ev(`(async () => {
    const seats = [...document.querySelectorAll('.seat.is-available')].slice(0, 2);
    seats.forEach(s => s.click());
    await new Promise(r => setTimeout(r, 200));
    return { chips: document.querySelectorAll('.picked-chip').length, total: document.querySelector('.total-price')?.textContent.trim(), btn: document.querySelector('.confirm-btn')?.textContent.replace(/\\s+/g,' ').trim() };
  })()`)
  ok(pickRes.chips === 2 && /^¥\d+(\.\d+)?$/.test(pickRes.total || ''), '选择 2 个座位并显示合计金额', JSON.stringify(pickRes))
  await cdp.shot('seats-selected')
  await cdp.ev(`document.querySelector('.confirm-btn').click()`)
  await sleep(1800)
  const payUrl = await cdp.ev('location.pathname')
  ok(payUrl.startsWith('/pay/'), '确认选座 → 跳转支付页', payUrl)
  ok((await cdp.ev(`document.querySelector('.amount-value')?.textContent.trim()`)) === pickRes.total, '支付页应付金额与选座合计一致')
  ok(/^\d{2}:\d{2}$/.test(await cdp.ev(`document.querySelector('.countdown')?.textContent.trim()`)), '支付页倒计时显示')
  await cdp.shot('pay')
  // 切换微信支付并支付
  await cdp.ev(`document.querySelectorAll('.method-btn')[1].click()`); await sleep(200)
  ok((await cdp.ev(`document.querySelectorAll('.method-btn')[1].classList.contains('active')`)), '切换微信支付')
  await cdp.ev(`document.querySelector('.pay-btn').click()`)
  await sleep(1800)
  ok((await cdp.ev('location.pathname')) === '/my/orders', '支付成功 → 跳转我的订单', await cdp.ev('location.href'))
  const firstCard = await cdp.ev(`(() => { const c = document.querySelector('.order-card'); return { text: c?.innerText.replace(/\\s+/g,' ').slice(0,140), status: c?.querySelector('.tag')?.textContent.trim() }; })()`)
  ok(firstCard.status === '已支付' && firstCard.text.includes('欢迎来龙餐馆'), '新订单出现在列表顶部且状态为已支付', JSON.stringify(firstCard))
  await cdp.shot('orders-paid')

  // 5. 退票流程（新订单可退）
  const hasRefundBtn = await cdp.ev(`!!document.querySelector('.order-card .act-amber')`)
  ok(hasRefundBtn, '已支付订单显示退票按钮')
  await cdp.ev(`document.querySelector('.order-card .act-amber').click()`)
  await sleep(500)
  await cdp.ev(`document.querySelector('.el-message-box__btns .el-button--primary').click()`)
  await sleep(1300)
  const refunded = await cdp.ev(`(() => { const c = document.querySelector('.order-card'); return c?.querySelector('.tag')?.textContent.trim() === '已退票' && !!c.querySelector('.act-amber') === false; })()`)
  ok(refunded, '确认退票后新订单（列表首条）状态变为已退票')

  // 6. 评价流程
  await cdp.goto('/my/orders?status=3', 1400)
  const hasCommentBtn = await cdp.ev(`!!document.querySelector('.order-card .el-button--primary')`)
  ok(hasCommentBtn, '已完成且未评价订单显示评价按钮')
  await cdp.ev(`[...document.querySelectorAll('.order-card')].find(c => c.querySelector('.el-button--primary'))?.querySelector('.el-button--primary').click()`)
  await sleep(2000)
  ok((await cdp.ev('location.search')).includes('comment=1') && (await cdp.ev(`!!document.querySelector('.review-form')`)), '评价按钮跳转详情页并显示评价表单', await cdp.ev('location.href'))
  // 用真实鼠标事件点击最后一颗星（Element Plus Rate 依赖 mousemove + click）
  const starPos = await cdp.ev(`(() => { const s = document.querySelectorAll('.review-form .el-rate__item'); const r = s[s.length - 1].getBoundingClientRect(); return { x: r.left + r.width - 3, y: r.top + r.height / 2 }; })()`)
  await cdp.send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: starPos.x, y: starPos.y, button: 'none' })
  await sleep(120)
  await cdp.send('Input.dispatchMouseEvent', { type: 'mousePressed', x: starPos.x, y: starPos.y, button: 'left', clickCount: 1 })
  await cdp.send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: starPos.x, y: starPos.y, button: 'left', clickCount: 1 })
  await sleep(250)
  ok((await cdp.ev(`document.querySelector('.review-score-preview')?.textContent.trim()`)) === '10 分', '点击星星完成评分（10 分）')
  const commentRes = await cdp.ev(`(async () => {
    const setInput = ${SET_INPUT};
    const ta = document.querySelector('.review-form textarea');
    setInput(ta, 'UI 自动化评价：欢迎来龙餐馆又燃又感动！');
    await new Promise(r => setTimeout(r, 200));
    document.querySelector('.review-form .el-button--primary').click();
    await new Promise(r => setTimeout(r, 1800));
    return { path: location.pathname + location.search, hasForm: !!document.querySelector('.review-form'), hasText: document.body.innerText.includes('UI 自动化评价：欢迎来龙餐馆又燃又感动！'), count: document.querySelector('#comment-section .count')?.textContent };
  })()`)
  ok(commentRes.hasText && !commentRes.hasForm, '提交评价成功、表单关闭且评价出现在列表', JSON.stringify(commentRes))
  await cdp.shot('comment-posted')

  // 7. 我的评价列表 + 删除（保留新增，稍后重置数据）
  await cdp.goto('/my/comments', 1400)
  ok((await cdp.ev(`document.body.innerText.includes('UI 自动化评价')`)), '我的评价列表显示新评价')
  // 打开删除弹窗截图后取消
  await cdp.ev(`document.querySelector('.c-card .del-btn').click()`); await sleep(450)
  ok((await cdp.ev(`document.querySelector('.el-message-box__title')?.textContent.trim()`)) === '删除评价', '删除评价确认弹窗')
  await cdp.shot('comment-delete-confirm')
  await cdp.ev(`document.querySelector('.el-message-box__btns .el-button:not(.el-button--primary)').click()`); await sleep(300)

  // 8. 退出登录 → 登录页管理员登录 → 后台
  await cdp.ev(`document.querySelector('.user-entry').click()`); await sleep(350)
  await cdp.ev(`[...document.querySelectorAll('.el-dropdown-menu__item')].find(i => i.textContent.includes('退出登录')).click()`); await sleep(900)
  ok((await cdp.ev(`!!document.querySelector('.btn-login')`)), '退出登录后恢复游客导航')
  await cdp.goto('/login?tab=admin', 900)
  const adminRes = await cdp.ev(`(async () => {
    const setInput = ${SET_INPUT};
    const inputs = document.querySelectorAll('.auth-form input');
    setInput(inputs[0], 'admin'); setInput(inputs[1], 'admin123');
    await new Promise(r => setTimeout(r, 150));
    document.querySelector('.auth-btn').click();
    await new Promise(r => setTimeout(r, 1800));
    return location.pathname;
  })()`)
  ok(adminRes === '/admin/dashboard', '管理员登录跳转数据看板', adminRes)
  await sleep(900)
  ok((await cdp.ev(`document.querySelectorAll('.stat-card').length`)) === 4, '看板 4 张统计卡片')
  ok((await cdp.ev(`document.querySelector('.stat-value')?.textContent.trim()`)) === '¥805.00', '今日票房显示 ¥805.00', await cdp.ev(`document.querySelector('.stat-value')?.textContent.trim()`))
  await cdp.shot('dashboard')

  // 9. 后台页面导航点击
  await cdp.ev(`[...document.querySelectorAll('.side-item')].find(i => i.textContent.includes('电影管理')).click()`); await sleep(1300)
  ok((await cdp.ev('location.pathname')) === '/admin/movies' && (await cdp.ev(`document.querySelectorAll('.el-table__body tr').length`)) === 8, '侧边栏进入电影管理且 8 条数据')
  await cdp.ev(`[...document.querySelectorAll('.side-item')].find(i => i.textContent.includes('影厅管理')).click()`); await sleep(1200)
  await cdp.ev(`document.querySelector('.link-btn.blue').click()`); await sleep(1300)
  ok((await cdp.ev('location.pathname')) === '/admin/halls/1/seats', '影厅管理 → 座位配置页')
  ok((await cdp.ev(`document.querySelectorAll('.sc-seat').length`)) === 80, '座位配置 80 个座位格')
  await cdp.ev(`document.querySelector('.save-btn').click()`); await sleep(900)
  ok((await cdp.ev(`document.body.innerText.includes('座位配置已保存') || !!document.querySelector('.el-message--success')`)), '保存座位配置成功提示')
  await cdp.shot('seat-config')

  // 10. 管理员退出登录
  await cdp.ev(`document.querySelector('.logout-btn').click()`); await sleep(1000)
  ok((await cdp.ev('location.pathname')) === '/login' && (await cdp.ev(`!!document.querySelector('.auth-card')`)), '管理员退出登录并返回登录页', await cdp.ev('location.href'))
  ok((await cdp.ev(`(() => { const raw = localStorage.getItem('gy_member'); return raw === null; })()`)), '退出后本地登录态已清除')

  console.log(`\n===== UI 流程结果：通过 ${pass}，失败 ${fail} =====`)
  process.exit(fail ? 1 : 0)
}
main().catch((e) => { console.error(e); process.exit(1) })
