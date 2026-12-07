<script setup>
import { ref, computed, onMounted } from 'vue'
import { analyticsApi } from '../api/services'
import { STATUS_LABELS, RISK_LABELS, describeError } from '../format'

const data = ref(null)
const error = ref('')

const cards = computed(() =>
  data.value
    ? [
        { label: 'Всего записей', value: data.value.total },
        { label: 'Активные', value: data.value.active },
        { label: 'В архиве', value: data.value.archived },
        { label: 'С резервным копированием', value: data.value.backupEnabledCount },
        { label: 'Среднее число ядер', value: Number(data.value.avgCoreCount ?? 0).toFixed(1) }
      ]
    : []
)

const groups = computed(() => {
  if (!data.value) return []
  const norm = (arr, labels) =>
    (arr || []).map((g) => ({ label: labels?.[g.key] || g.key || g.name, count: g.count }))
  return [
    { title: 'По дата-центрам', rows: norm(data.value.byDataCenter) },
    { title: 'По статусу', rows: norm(data.value.byStatus, STATUS_LABELS) },
    { title: 'По уровню риска', rows: norm(data.value.byRisk, RISK_LABELS) }
  ]
})

function width(rows, count) {
  const max = Math.max(1, ...rows.map((r) => r.count))
  return `${(count / max) * 100}%`
}

onMounted(async () => {
  try {
    data.value = await analyticsApi.summary()
  } catch (e) {
    error.value = describeError(e)
  }
})
</script>

<template>
  <section>
    <header class="page-head"><h1>Аналитика</h1></header>
    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <div v-if="data" class="cards">
      <div v-for="c in cards" :key="c.label" class="stat">
        <div class="stat-value">{{ c.value }}</div>
        <div class="stat-label">{{ c.label }}</div>
      </div>
    </div>
    <div v-if="data" class="groups">
      <div v-for="g in groups" :key="g.title" class="panel">
        <h2>{{ g.title }}</h2>
        <p v-if="!g.rows.length" class="muted">Нет данных</p>
        <div v-for="r in g.rows" :key="r.label" class="bar-row">
          <span class="bar-label">{{ r.label }}</span>
          <span class="bar"><span class="bar-fill" :style="{ width: width(g.rows, r.count) }"></span></span>
          <span class="bar-count">{{ r.count }}</span>
        </div>
      </div>
    </div>
  </section>
</template>
