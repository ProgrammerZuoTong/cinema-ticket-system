// 金额：去掉多余小数 0（90.00 -> 90，90.50 -> 90.5）
export function formatMoney(value) {
  const n = Number(value || 0)
  if (!Number.isFinite(n)) return '0'
  return Number.isInteger(n) ? String(n) : String(Number(n.toFixed(2)))
}

// 金额：固定两位小数（后台统计 / 表格）
export function formatMoney2(value) {
  const n = Number(value || 0)
  return Number.isFinite(n) ? n.toFixed(2) : '0.00'
}

// '2026-12-18 19:00:00' -> '2026-12-18 19:00'
export function formatDateTime(value, len = 16) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, len)
}

// 秒 -> mm:ss
export function formatCountdown(seconds) {
  const s = Math.max(0, Math.floor(Number(seconds) || 0))
  const m = Math.floor(s / 60)
  const r = s % 60
  return `${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`
}

const WEEK_NAMES = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

// 生成从今天开始 n 天的日期选项
export function buildDateTabs(n = 7) {
  const list = []
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  for (let i = 0; i < n; i++) {
    const d = new Date(today.getTime() + i * 86400000)
    const y = d.getFullYear()
    const m = String(d.getMonth() + 1).padStart(2, '0')
    const day = String(d.getDate()).padStart(2, '0')
    list.push({
      value: `${y}-${m}-${day}`,
      top: i === 0 ? '今天' : i === 1 ? '明天' : `${Number(m)}/${Number(day)}`,
      bottom: WEEK_NAMES[d.getDay()],
      full: `${y}-${m}-${day} ${WEEK_NAMES[d.getDay()]}`
    })
  }
  return list
}
