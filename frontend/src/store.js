// 本地登录态与权限判断的简单封装（前端仅用于隐藏按钮，真正的校验在后端）
import { reactive } from 'vue'

const state = reactive({
  user: JSON.parse(localStorage.getItem('venue_user') || 'null')
})

export function setAuth(token, user) {
  localStorage.setItem('venue_token', token)
  localStorage.setItem('venue_user', JSON.stringify(user))
  state.user = user
}

export function updateUser(user) {
  localStorage.setItem('venue_user', JSON.stringify(user))
  state.user = user
}

export function clearAuth() {
  localStorage.removeItem('venue_token')
  localStorage.removeItem('venue_user')
  state.user = null
}

export function getUser() {
  return state.user
}

export function hasPerm(code) {
  return !!(state.user && state.user.permissions && state.user.permissions.includes(code))
}

export function hasRole(code) {
  return !!(state.user && state.user.roles && state.user.roles.includes(code))
}

export const STATUS_LABELS = {
  PENDING: '待审批',
  APPROVED: '已通过',
  REJECTED: '已驳回',
  CANCELLED: '已取消',
  COMPLETED: '已完成'
}

export const STATUS_OPTIONS = Object.keys(STATUS_LABELS).map((value) => ({
  value,
  label: STATUS_LABELS[value]
}))

export { state }
