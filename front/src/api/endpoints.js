export const E = {
  login: '/api/auth/login',
  refresh: '/api/auth/refresh',
  logout: '/api/auth/logout',
  me: '/api/auth/me',
  changePassword: '/api/auth/change-password',
  vps: '/api/vps',
  vpsOne: (id) => `/api/vps/${id}`,
  vpsRestore: (id) => `/api/vps/${id}/restore`,
  vpsPermanent: (id) => `/api/vps/${id}/permanent`,
  vpsBulk: '/api/vps/bulk',
  importPreview: '/api/vps/import/preview',
  importApply: '/api/vps/import/apply',
  exportCsv: '/api/vps/export',
  notes: (id) => `/api/vps/${id}/notes`,
  note: (id, noteId) => `/api/vps/${id}/notes/${noteId}`,
  dataCenters: '/api/data-centers',
  dataCenter: (id) => `/api/data-centers/${id}`,
  analytics: '/api/analytics/summary',
  users: '/api/admin/users',
  user: (id) => `/api/admin/users/${id}`,
  resetPassword: (id) => `/api/admin/users/${id}/reset-password`,
  audit: '/api/admin/audit'
}

export const OS_LIST = ['DEBIAN', 'UBUNTU', 'WINDOWS']
export const STATUS_LIST = ['RUNNING', 'STOPPED']
export const RISK_LIST = ['LOW', 'MEDIUM', 'HIGH']
export const ROLE_LIST = ['USER', 'SUPPORT', 'ADMIN']
export const CORE_OPS = [
  { value: 'eq', label: '=' },
  { value: 'gt', label: '>' },
  { value: 'gte', label: '≥' },
  { value: 'lt', label: '<' },
  { value: 'lte', label: '≤' }
]
export const BULK_ACTIONS = {
  ARCHIVE: 'ARCHIVE',
  RESTORE: 'RESTORE',
  SET_STATUS: 'SET_STATUS',
  ADD_TAG: 'ADD_TAG',
  REMOVE_TAG: 'REMOVE_TAG'
}
export const MAX_PAGE_SIZE = 100
