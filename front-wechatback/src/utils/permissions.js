import service from '@/utils/request.js'

export const ROLES = Object.freeze({
  WATER: 'water',
  OPERATOR: 'operator',
  ADMIN: 'admin'
})

const DEFAULT_PATHS = Object.freeze({
  [ROLES.WATER]: '/workNotice',
  [ROLES.OPERATOR]: '/learnDriving',
  [ROLES.ADMIN]: '/trafficParking204'
})

let currentUserCache = null

export function normalizeRole(role) {
  const value = String(role || '').trim().toLowerCase()
  if (value === 'manage' || value === 'super') return ROLES.ADMIN
  return value
}

export function getStoredRole() {
  return normalizeRole(localStorage.getItem('role'))
}

export function getDefaultPath(role = getStoredRole()) {
  return DEFAULT_PATHS[normalizeRole(role)] || '/login'
}

export function canAccess(allowedRoles, role = getStoredRole()) {
  return !allowedRoles?.length || allowedRoles.includes(normalizeRole(role))
}

export function clearSession() {
  currentUserCache = null
  localStorage.removeItem('token')
  localStorage.removeItem('role')
  localStorage.removeItem('userInfo')
}

export async function loadCurrentUser(force = false) {
  if (!force && currentUserCache?.role) return currentUserCache

  const response = await service.get('/v1/user/getUserInfo', { showLoading: false })
  const user = response.data || {}
  user.role = normalizeRole(user.role)
  localStorage.setItem('role', user.role)
  localStorage.setItem('userInfo', JSON.stringify(user))
  currentUserCache = user
  return user
}
