export const equipmentStatus = {
  AVAILABLE: { label: '可借用', type: 'success' },
  MAINTENANCE: { label: '维护中', type: 'warning' },
  RETIRED: { label: '已报废', type: 'info' }
}

export const borrowState = {
  PENDING: { label: '待审批', type: 'warning' },
  APPROVED: { label: '待领取', type: 'primary' },
  BORROWED: { label: '借用中', type: 'success' },
  RETURNED: { label: '已归还', type: 'info' },
  REJECTED: { label: '已驳回', type: 'danger' },
  CANCELLED: { label: '已取消', type: 'info' }
}

export function formatTime(value) {
  if (!value) return '—'
  return new Date(value).toLocaleString('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', hour12: false
  }).replaceAll('/', '-')
}

export function toIso(value) {
  return value instanceof Date ? value.toISOString() : new Date(value).toISOString()
}

export function defaultBorrowWindow() {
  const start = new Date()
  start.setMinutes(0, 0, 0)
  start.setHours(start.getHours() + 1)
  const end = new Date(start)
  end.setHours(end.getHours() + 2)
  return [start, end]
}
