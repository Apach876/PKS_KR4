<script setup>
import { reactive, ref, onMounted, watch } from 'vue'
import Pagination from '../components/Pagination.vue'
import { auditApi } from '../api/services'
import { formatDate, describeError, pageOf } from '../format'

const items = ref([])
const total = ref(0)
const q = ref('')
const sort = reactive({ field: 'createdAt', dir: 'desc' })
const paging = reactive({ page: 0, size: 20 })
const error = ref('')

const columns = [
  { key: 'createdAt', label: 'Время', sortable: true },
  { key: 'username', label: 'Пользователь', sortable: true },
  { key: 'eventType', label: 'Событие', sortable: true },
  { key: 'entityType', label: 'Сущность' },
  { key: 'entityId', label: 'UUID' },
  { key: 'description', label: 'Описание' },
  { key: 'correlationId', label: 'Correlation ID' }
]

async function load() {
  error.value = ''
  try {
    const p = pageOf(
      await auditApi.list({
        q: q.value.trim() || undefined,
        sort: `${sort.field},${sort.dir}`,
        page: paging.page,
        size: paging.size
      })
    )
    items.value = p.items
    total.value = p.total
  } catch (e) {
    error.value = describeError(e)
  }
}

function toggleSort(col) {
  if (!col.sortable) return
  if (sort.field === col.key) sort.dir = sort.dir === 'asc' ? 'desc' : 'asc'
  else {
    sort.field = col.key
    sort.dir = 'asc'
  }
}

let timer
watch(q, () => {
  clearTimeout(timer)
  timer = setTimeout(() => {
    paging.page = 0
    load()
  }, 350)
})
watch(() => [sort.field, sort.dir], () => {
  paging.page = 0
  load()
})
watch(() => [paging.page, paging.size], load)
onMounted(load)
</script>

<template>
  <section>
    <header class="page-head"><h1>Журнал аудита</h1></header>
    <div class="filters">
      <input v-model="q" type="search" placeholder="Поиск по событиям" class="grow" />
    </div>
    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <div class="table-wrap">
      <table>
        <thead>
          <tr>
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
          </tr>
        </thead>
        <tbody>
          <tr v-if="!items.length"><td :colspan="columns.length" class="empty">Событий не найдено.</td></tr>
          <tr v-for="a in items" :key="a.id">
            <td>{{ formatDate(a.createdAt) }}</td>
            <td>{{ a.username }}</td>
            <td>{{ a.eventType }}</td>
            <td>{{ a.entityType }}</td>
            <td class="mono">{{ a.entityId }}</td>
            <td>{{ a.description }}</td>
            <td class="mono">{{ a.correlationId }}</td>
          </tr>
        </tbody>
      </table>
    </div>
    <Pagination v-model:page="paging.page" v-model:size="paging.size" :total="total" />
  </section>
</template>
