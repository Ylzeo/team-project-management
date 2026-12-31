import dayjs from 'dayjs'

export const PROJECT_STATUS = {
  PLANNING: { label: '规划中', type: 'info', color: '#94a3b8' },
  IN_PROGRESS: { label: '进行中', type: 'primary', color: '#4f6ef7' },
  FINISHED: { label: '已完成', type: 'success', color: '#18a058' },
  ARCHIVED: { label: '已归档', type: 'warning', color: '#f59e0b' }
}

export const PROJECT_STATUS_OPTIONS = Object.keys(PROJECT_STATUS).map((key) => ({
  value: key,
  label: PROJECT_STATUS[key].label
}))

export const TASK_STATUS = {
  TODO: { label: '待处理', type: 'info', color: '#94a3b8' },
  DOING: { label: '进行中', type: 'primary', color: '#4f6ef7' },
  DONE: { label: '已完成', type: 'success', color: '#18a058' }
}

export const TASK_STATUS_OPTIONS = Object.keys(TASK_STATUS).map((key) => ({
  value: key,
  label: TASK_STATUS[key].label
}))

export const PRIORITY = {
  HIGH: { label: '高优先级', short: '高', type: 'danger', color: '#e5484d' },
  MEDIUM: { label: '中优先级', short: '中', type: 'warning', color: '#f59e0b' },
  LOW: { label: '低优先级', short: '低', type: 'info', color: '#94a3b8' }
}

export const PRIORITY_OPTIONS = Object.keys(PRIORITY).map((key) => ({
  value: key,
  label: PRIORITY[key].label
}))

export const WARNING_TYPE = {
  OVERDUE: { label: '已逾期', type: 'danger', color: '#e5484d' },
  DUE_SOON: { label: '即将到期', type: 'warning', color: '#f59e0b' }
}

export const ROLE_LABEL = {
  ADMIN: '系统管理员',
  USER: '普通用户'
}

export const BIZ_ROLE_LABEL = {
  OWNER: '团队负责人',
  MANAGER: '项目负责人',
  MEMBER: '普通成员'
}

export const USER_STATUS = {
  1: { label: '启用', type: 'success' },
  0: { label: '停用', type: 'danger' }
}

export function fmtDate(value) {
  return value ? dayjs(value).format('YYYY-MM-DD') : '-'
}

export function fmtDateTime(value) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-'
}

export function fromNow(value) {
  if (!value) return '-'
  const diff = Date.now() - dayjs(value).valueOf()
  const minute = 60000
  if (diff < minute) return '刚刚'
  if (diff < 60 * minute) return Math.floor(diff / minute) + ' 分钟前'
  if (diff < 24 * 60 * minute) return Math.floor(diff / (60 * minute)) + ' 小时前'
  if (diff < 30 * 24 * 60 * minute) return Math.floor(diff / (24 * 60 * minute)) + ' 天前'
  return dayjs(value).format('YYYY-MM-DD')
}

export function percent(value) {
  const num = Number(value || 0)
  return Number.isInteger(num) ? String(num) : num.toFixed(1)
}

export function remainText(hours) {
  if (hours === null || hours === undefined) return '-'
  if (hours < 0) {
    const h = Math.abs(hours)
    return h >= 24 ? '逾期 ' + Math.floor(h / 24) + ' 天' : '逾期 ' + h + ' 小时'
  }
  return hours >= 24 ? '剩余 ' + Math.floor(hours / 24) + ' 天' : '剩余 ' + hours + ' 小时'
}

export function roleLabel(role) {
  return ROLE_LABEL[role] || BIZ_ROLE_LABEL[role] || role || '成员'
}
