export const STATUS_LABELS = { RUNNING: 'Работает', STOPPED: 'Остановлен' }
export const RISK_LABELS = { LOW: 'Низкий', MEDIUM: 'Средний', HIGH: 'Высокий' }
export const ROLE_LABELS = { USER: 'Просмотр', SUPPORT: 'Редактирование', ADMIN: 'Администратор' }

export function formatDate(value) {
  if (!value) return '—'
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return String(value)
  return d.toLocaleString('ru-RU', { dateStyle: 'short', timeStyle: 'short' })
}

export function describeError(e) {
  if (e?.status === 409) return 'Запись уже изменили. Обновите данные и повторите.'
  if (e?.status === 403) return 'Недостаточно прав для этого действия.'
  if (e?.fieldErrors?.length) return e.fieldErrors.map((f) => (f.field ? `${f.field}: ${f.message}` : f.message)).join('. ')
  return e?.message || 'Неизвестная ошибка'
}

export function pageOf(data) {
  return {
    items: data?.content ?? [],
    total: data?.totalElements ?? 0
  }
}
