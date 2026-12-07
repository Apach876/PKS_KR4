import { http } from './client'
import { E } from './endpoints'

export const authApi = {
  login: (username, password) => http.post(E.login, { username, password }, { auth: false }),
  logout: (refreshToken) => http.post(E.logout, { refreshToken }),
  me: () => http.get(E.me),
  changePassword: (currentPassword, newPassword) =>
    http.post(E.changePassword, { currentPassword, newPassword })
}

export const vpsApi = {
  list: (params) => http.get(E.vps, params),
  get: (id) => http.get(E.vpsOne(id)),
  create: (data) => http.post(E.vps, data),
  update: (id, data) => http.put(E.vpsOne(id), data),
  archive: (id) => http.del(E.vpsOne(id)),
  restore: (id) => http.post(E.vpsRestore(id)),
  remove: (id) => http.del(E.vpsPermanent(id)),
  bulk: (ids, action, value) => http.post(E.vpsBulk, { ids, action, value }),
  exportCsv: (params) => http.download(E.exportCsv, params, 'vps.csv'),
  importPreview: (file, mode) => {
    const form = new FormData()
    form.append('file', file)
    form.append('mode', mode)
    return http.upload(E.importPreview, form)
  },
  importApply: (importId, mode) => http.post(E.importApply, { importId, mode })
}

export const notesApi = {
  list: (vpsId) => http.get(E.notes(vpsId)),
  create: (vpsId, data) => http.post(E.notes(vpsId), data),
  update: (vpsId, noteId, data) => http.put(E.note(vpsId, noteId), data),
  remove: (vpsId, noteId) => http.del(E.note(vpsId, noteId))
}

export const dataCentersApi = {
  list: (params) => http.get(E.dataCenters, params),
  create: (data) => http.post(E.dataCenters, data),
  update: (id, data) => http.put(E.dataCenter(id), data)
}

export const analyticsApi = {
  summary: () => http.get(E.analytics)
}

export const usersApi = {
  list: (params) => http.get(E.users, params),
  create: (data) => http.post(E.users, data),
  update: (id, data) => http.put(E.user(id), data),
  resetPassword: (id) => http.post(E.resetPassword(id))
}

export const auditApi = {
  list: (params) => http.get(E.audit, params)
}
