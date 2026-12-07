import { E } from './endpoints'

const BASE_URL = import.meta.env.VITE_API_URL || ''
const ACCESS_KEY = 'accessToken'
const REFRESH_KEY = 'refreshToken'

export class ApiError extends Error {
  constructor(message, status, data) {
    super(message)
    this.status = status
    this.data = data
    this.fieldErrors = Array.isArray(data?.errors) ? data.errors : []
  }
}

export const tokens = {
  get access() {
    return localStorage.getItem(ACCESS_KEY)
  },
  get refresh() {
    return localStorage.getItem(REFRESH_KEY)
  },
  set(access, refresh) {
    if (access) localStorage.setItem(ACCESS_KEY, access)
    if (refresh) localStorage.setItem(REFRESH_KEY, refresh)
  },
  clear() {
    localStorage.removeItem(ACCESS_KEY)
    localStorage.removeItem(REFRESH_KEY)
  }
}

let onAuthLost = () => {}
export function setAuthLostHandler(fn) {
  onAuthLost = fn
}

let refreshing = null

async function refreshTokens() {
  if (!tokens.refresh) throw new ApiError('Сессия истекла', 401, null)
  if (!refreshing) {
    refreshing = fetch(`${BASE_URL}${E.refresh}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: tokens.refresh })
    })
      .then(async (res) => {
        if (!res.ok) throw new ApiError('Сессия истекла', 401, null)
        const data = await res.json()
        tokens.set(data.accessToken, data.refreshToken)
      })
      .finally(() => {
        refreshing = null
      })
  }
  return refreshing
}

function buildQuery(params) {
  const sp = new URLSearchParams()
  Object.entries(params || {}).forEach(([key, value]) => {
    if (value === undefined || value === null || value === '') return
    if (Array.isArray(value)) value.forEach((v) => sp.append(key, v))
    else sp.append(key, value)
  })
  const s = sp.toString()
  return s ? `?${s}` : ''
}

async function parse(response) {
  const text = await response.text()
  if (!text) return null
  try {
    return JSON.parse(text)
  } catch {
    return text
  }
}

function errorFrom(response, data) {
  const message =
    (data && typeof data === 'object' && (data.message || data.detail || data.error)) ||
    (typeof data === 'string' && data) ||
    `Ошибка запроса (${response.status})`
  return new ApiError(message, response.status, data)
}

async function send(path, { method = 'GET', body, params, form, auth = true, raw = false, retry = true } = {}) {
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (auth && tokens.access) headers['Authorization'] = `Bearer ${tokens.access}`

  let response
  try {
    response = await fetch(`${BASE_URL}${path}${buildQuery(params)}`, {
      method,
      headers,
      body: form || (body !== undefined ? JSON.stringify(body) : undefined)
    })
  } catch {
    throw new ApiError('Сервер недоступен', 0, null)
  }

  if (response.status === 401 && auth && retry && tokens.refresh) {
    try {
      await refreshTokens()
    } catch {
      tokens.clear()
      onAuthLost()
      throw new ApiError('Сессия истекла, войдите снова', 401, null)
    }
    return send(path, { method, body, params, form, auth, raw, retry: false })
  }

  if (response.status === 401 && auth) {
    tokens.clear()
    onAuthLost()
  }

  if (!response.ok) throw errorFrom(response, await parse(response))
  if (raw) return response
  return parse(response)
}

export const http = {
  get: (path, params) => send(path, { params }),
  post: (path, body, opts) => send(path, { method: 'POST', body, ...opts }),
  put: (path, body) => send(path, { method: 'PUT', body }),
  del: (path, body) => send(path, { method: 'DELETE', body }),
  upload: (path, form, params) => send(path, { method: 'POST', form, params }),
  async download(path, params, fallbackName) {
    const response = await send(path, { params, raw: true })
    const blob = await response.blob()
    const disposition = response.headers.get('Content-Disposition') || ''
    const match = /filename="?([^";]+)"?/i.exec(disposition)
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = match ? match[1] : fallbackName
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(url)
  }
}
