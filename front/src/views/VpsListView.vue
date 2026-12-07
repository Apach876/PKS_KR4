<script setup>
import { reactive, ref, computed, onMounted, watch } from 'vue'
import { RouterLink } from 'vue-router'
import Pagination from '../components/Pagination.vue'
import VpsFormModal from '../components/VpsFormModal.vue'
import { vpsApi, dataCentersApi } from '../api/services'
import { auth } from '../auth'
import { OS_LIST, STATUS_LIST, RISK_LIST, CORE_OPS, BULK_ACTIONS, MAX_PAGE_SIZE } from '../api/endpoints'
import { STATUS_LABELS, RISK_LABELS, describeError, pageOf } from '../format'

const filters = reactive({
  q: '',
  dataCenterId: '',
  status: '',
  os: '',
  risk: '',
  backup: '',
  tag: '',
  archived: 'false',
  cores: '',
  coresOp: 'gte'
})
const sort = reactive({ field: 'createdAt', dir: 'desc' })
const paging = reactive({ page: 0, size: 20 })

const items = ref([])
const total = ref(0)
const loading = ref(false)
const error = ref('')
const notice = ref('')
const centers = ref([])
const selected = ref([])
const formFor = ref(undefined)
const bulk = reactive({ action: '', value: '' })
const bulkResult = ref(null)

const columns = [
  { key: 'externalId', label: 'Код', sortable: true },
  { key: 'name', label: 'Название', sortable: true },
  { key: 'os', label: 'ОС' },
  { key: 'status', label: 'Статус', sortable: true },
  { key: 'coreCount', label: 'Ядра', sortable: true },
  { key: 'risk', label: 'Риск' },
  { key: 'dataCenter', label: 'Дата-центр' },
  { key: 'createdAt', label: 'Создан', sortable: true }
]

const queryParams = computed(() => ({
  q: filters.q.trim() || undefined,
  dataCenterId: filters.dataCenterId || undefined,
  status: filters.status || undefined,
  os: filters.os || undefined,
  risk: filters.risk || undefined,
  backup: filters.backup || undefined,
  tag: filters.tag.trim() || undefined,
  archived: filters.archived === 'all' ? undefined : filters.archived,
  cores: filters.cores === '' ? undefined : filters.cores,
  coresOp: filters.cores === '' ? undefined : filters.coresOp,
  sort: `${sort.field},${sort.dir}`
}))

const allSelected = computed(() => items.value.length > 0 && items.value.every((i) => selected.value.includes(i.id)))

async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await vpsApi.list({
      ...queryParams.value,
      page: paging.page,
      size: Math.min(paging.size, MAX_PAGE_SIZE)
    })
    const p = pageOf(data)
    items.value = p.items
    total.value = p.total
    selected.value = selected.value.filter((id) => p.items.some((i) => i.id === id))
  } catch (e) {
    error.value = describeError(e)
  } finally {
    loading.value = false
  }
}

let timer
watch(
  () => [filters.q, filters.tag, filters.cores],
  () => {
    clearTimeout(timer)
    timer = setTimeout(() => {
      paging.page = 0
      load()
    }, 350)
  }
)

watch(
  () => [filters.dataCenterId, filters.status, filters.os, filters.risk, filters.backup, filters.archived, filters.coresOp, sort.field, sort.dir],
  () => {
    paging.page = 0
    load()
  }
)

watch(() => [paging.page, paging.size], load)

function toggleSort(col) {
  if (!col.sortable) return
  if (sort.field === col.key) sort.dir = sort.dir === 'asc' ? 'desc' : 'asc'
  else {
    sort.field = col.key
    sort.dir = 'asc'
  }
}

function toggleAll() {
  selected.value = allSelected.value ? [] : items.value.map((i) => i.id)
}

function resetFilters() {
  Object.assign(filters, {
    q: '', dataCenterId: '', status: '', os: '', risk: '', backup: '', tag: '', archived: 'false', cores: '', coresOp: 'gte'
  })
}

async function runBulk() {
  if (!bulk.action || !selected.value.length) return
  if ((bulk.action === 'SET_STATUS' || bulk.action === 'ADD_TAG' || bulk.action === 'REMOVE_TAG') && !bulk.value) return
  error.value = ''
  try {
    bulkResult.value = await vpsApi.bulk(selected.value, bulk.action, bulk.value || undefined)
    selected.value = []
    bulk.action = ''
    bulk.value = ''
    await load()
  } catch (e) {
    error.value = describeError(e)
  }
}

async function archiveOne(item) {
  if (!confirm(`Архивировать «${item.name}»?`)) return
  try {
    await vpsApi.archive(item.id)
    await load()
  } catch (e) {
    error.value = describeError(e)
  }
}

async function restoreOne(item) {
  try {
    await vpsApi.restore(item.id)
    await load()
  } catch (e) {
    error.value = describeError(e)
  }
}

async function exportCsv() {
  error.value = ''
  try {
    await vpsApi.exportCsv(queryParams.value)
  } catch (e) {
    error.value = describeError(e)
  }
}

function onSaved() {
  formFor.value = undefined
  notice.value = 'Сохранено'
  setTimeout(() => (notice.value = ''), 2500)
  load()
}

onMounted(async () => {
  load()
  try {
    const data = await dataCentersApi.list({ size: 100 })
    centers.value = Array.isArray(data) ? data : pageOf(data).items
  } catch {
    centers.value = []
  }
})
</script>

<template>
  <section>
    <header class="page-head">
      <h1>Серверы</h1>
      <div class="head-actions">
        <button class="btn btn-ghost" @click="exportCsv">Экспорт CSV</button>
        <button v-if="auth.canEdit.value" class="btn" @click="formFor = null">Добавить сервер</button>
      </div>
    </header>

    <div class="filters">
      <input v-model="filters.q" type="search" placeholder="Поиск по коду и названию" class="grow" />
      <select v-model="filters.dataCenterId" aria-label="Дата-центр">
        <option value="">Все дата-центры</option>
        <option v-for="c in centers" :key="c.id" :value="c.id">{{ c.name }}</option>
      </select>
      <select v-model="filters.status" aria-label="Статус">
        <option value="">Любой статус</option>
        <option v-for="s in STATUS_LIST" :key="s" :value="s">{{ STATUS_LABELS[s] }}</option>
      </select>
      <select v-model="filters.os" aria-label="ОС">
        <option value="">Любая ОС</option>
        <option v-for="o in OS_LIST" :key="o" :value="o">{{ o }}</option>
      </select>
      <select v-model="filters.risk" aria-label="Риск">
        <option value="">Любой риск</option>
        <option v-for="r in RISK_LIST" :key="r" :value="r">{{ RISK_LABELS[r] }}</option>
      </select>
      <select v-model="filters.backup" aria-label="Резервное копирование">
        <option value="">Бэкап: любой</option>
        <option value="true">С бэкапом</option>
        <option value="false">Без бэкапа</option>
      </select>
      <input v-model="filters.tag" type="text" placeholder="Тег" class="narrow" />
      <span class="inline">
        <select v-model="filters.coresOp" aria-label="Операция">
          <option v-for="op in CORE_OPS" :key="op.value" :value="op.value">{{ op.label }}</option>
        </select>
        <input v-model="filters.cores" type="number" min="0" placeholder="Ядра" class="narrow" />
      </span>
      <select v-model="filters.archived" aria-label="Архив">
        <option value="false">Активные</option>
        <option value="true">Архивные</option>
        <option value="all">Все</option>
      </select>
      <button class="btn btn-ghost btn-sm" @click="resetFilters">Сбросить</button>
    </div>

    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <p v-if="notice" class="notice">{{ notice }}</p>

    <div v-if="selected.length && auth.canEdit.value" class="bulk">
      <strong>Выбрано: {{ selected.length }}</strong>
      <select v-model="bulk.action">
        <option value="">Действие</option>
        <option :value="BULK_ACTIONS.ARCHIVE">Архивировать</option>
        <option :value="BULK_ACTIONS.RESTORE">Восстановить</option>
        <option :value="BULK_ACTIONS.SET_STATUS">Сменить статус</option>
        <option :value="BULK_ACTIONS.ADD_TAG">Добавить тег</option>
        <option :value="BULK_ACTIONS.REMOVE_TAG">Удалить тег</option>
      </select>
      <select v-if="bulk.action === 'SET_STATUS'" v-model="bulk.value">
        <option value="">Статус</option>
        <option v-for="s in STATUS_LIST" :key="s" :value="s">{{ STATUS_LABELS[s] }}</option>
      </select>
      <input v-if="bulk.action === 'ADD_TAG' || bulk.action === 'REMOVE_TAG'" v-model="bulk.value" placeholder="Тег" class="narrow" />
      <button class="btn btn-sm" :disabled="!bulk.action" @click="runBulk">Применить</button>
    </div>

    <div v-if="bulkResult" class="bulk-result">
      <div>
        Успешно: {{ bulkResult.succeeded?.length ?? 0 }}, с ошибкой: {{ bulkResult.failed?.length ?? 0 }}
        <button class="btn btn-ghost btn-sm" @click="bulkResult = null">Скрыть</button>
      </div>
      <ul v-if="bulkResult.failed?.length">
        <li v-for="f in bulkResult.failed" :key="f.id">{{ f.id }}: {{ f.message }}</li>
      </ul>
    </div>

    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th v-if="auth.canEdit.value" class="check-col">
              <input type="checkbox" :checked="allSelected" @change="toggleAll" aria-label="Выбрать все" />
            </th>
            <th
              v-for="col in columns"
              :key="col.key"
              :class="{ sortable: col.sortable }"
              :aria-sort="sort.field === col.key ? (sort.dir === 'asc' ? 'ascending' : 'descending') : undefined"
              @click="toggleSort(col)"
            >
              {{ col.label }}
              <span v-if="sort.field === col.key">{{ sort.dir === 'asc' ? '▲' : '▼' }}</span>
            </th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!loading && !items.length">
            <td :colspan="columns.length + 2" class="empty">Ничего не найдено. Измените фильтры или добавьте сервер.</td>
          </tr>
          <tr v-for="item in items" :key="item.id" :class="{ archived: item.archived }">
            <td v-if="auth.canEdit.value" class="check-col">
              <input type="checkbox" v-model="selected" :value="item.id" :aria-label="`Выбрать ${item.name}`" />
            </td>
            <td>{{ item.externalId }}</td>
            <td>
              <RouterLink :to="{ name: 'vps-detail', params: { id: item.id } }">{{ item.name }}</RouterLink>
              <span v-for="t in item.tags" :key="t" class="tag tag-sm">{{ t }}</span>
            </td>
            <td>{{ item.os }}</td>
            <td><span class="badge" :class="`s-${item.status}`">{{ STATUS_LABELS[item.status] || item.status }}</span></td>
            <td>{{ item.coreCount }}</td>
            <td><span class="badge" :class="`r-${item.risk}`">{{ RISK_LABELS[item.risk] || item.risk }}</span></td>
            <td>{{ item.dataCenter?.name }}</td>
            <td>{{ new Date(item.createdAt).toLocaleDateString('ru-RU') }}</td>
            <td class="row-actions">
              <template v-if="auth.canEdit.value">
                <button class="btn btn-ghost btn-sm" @click="formFor = item">Изменить</button>
                <button v-if="!item.archived" class="btn btn-ghost btn-sm" @click="archiveOne(item)">В архив</button>
                <button v-else class="btn btn-ghost btn-sm" @click="restoreOne(item)">Восстановить</button>
              </template>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <Pagination v-model:page="paging.page" v-model:size="paging.size" :total="total" />

    <VpsFormModal v-if="formFor !== undefined" :vps="formFor" @close="formFor = undefined" @saved="onSaved" />
  </section>
</template>
