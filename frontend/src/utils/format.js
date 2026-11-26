/** 展示格式化：接口里的时间都是 `yyyy-MM-dd'T'HH:mm:ss`，日期是 `yyyy-MM-dd` */

export function fmtDateTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

export function fmtDate(value) {
  if (!value) return '-'
  return String(value).slice(0, 10)
}

/** 2026-11 → 2026 年 11 月 */
export function fmtMonth(value) {
  if (!value) return ''
  const [y, m] = String(value).split('-')
  return `${y} 年 ${Number(m)} 月`
}

export function today() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

export function currentMonth() {
  return today().slice(0, 7)
}

/** 当前月份 ±n 月，返回 yyyy-MM */
export function shiftMonth(month, delta) {
  const [y, m] = month.split('-').map(Number)
  const d = new Date(y, m - 1 + delta, 1)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}

/** 星期几，中文 */
export function weekday(dateStr) {
  return '日一二三四五六'[new Date(`${dateStr}T00:00:00`).getDay()]
}

/** 秒 → "x 分 x 秒" */
export function fmtDuration(seconds) {
  if (!seconds && seconds !== 0) return '-'
  const m = Math.floor(seconds / 60)
  const s = seconds % 60
  return m ? `${m} 分 ${s} 秒` : `${s} 秒`
}
