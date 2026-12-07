<script setup>
import { ref, computed } from 'vue'
import { vpsApi } from '../api/services'
import { describeError } from '../format'

const file = ref(null)
const mode = ref('NEW_ONLY')
const preview = ref(null)
const result = ref(null)
const error = ref('')
const loading = ref(false)

const canApply = computed(() => preview.value && preview.value.validRows > 0 && !loading.value)

function onFile(e) {
  file.value = e.target.files[0] || null
  preview.value = null
  result.value = null
  error.value = ''
}

async function check() {
  if (!file.value) return
  loading.value = true
  error.value = ''
  result.value = null
  try {
    preview.value = await vpsApi.importPreview(file.value, mode.value)
  } catch (e) {
    preview.value = null
    error.value = describeError(e)
  } finally {
    loading.value = false
  }
}

async function apply() {
  if (!canApply.value) return
  loading.value = true
  error.value = ''
  try {
    result.value = await vpsApi.importApply(preview.value.importId, mode.value)
    preview.value = null
  } catch (e) {
    error.value = describeError(e)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section>
    <header class="page-head"><h1>Импорт CSV</h1></header>

    <div class="panel">
      <div class="form-grid">
        <label class="field full">
          <span>Файл CSV</span>
          <input type="file" accept=".csv,text/csv" @change="onFile" />
        </label>
        <label class="field full">
          <span>Режим импорта</span>
          <select v-model="mode" @change="preview = null">
            <option value="NEW_ONLY">Только новые записи</option>
            <option value="UPDATE_BY_EXTERNAL_ID">Обновлять по внешнему коду</option>
          </select>
        </label>
        <div class="actions full">
          <button class="btn btn-ghost" :disabled="!file || loading" @click="check">Проверить файл</button>
          <button class="btn" :disabled="!canApply" @click="apply">Применить импорт</button>
        </div>
      </div>
    </div>

    <p v-if="error" class="error" role="alert">{{ error }}</p>

    <div v-if="preview" class="panel">
      <h2>Результат проверки</h2>
      <p>Корректных строк: <strong>{{ preview.validRows }}</strong>, с ошибками: <strong>{{ preview.invalidRows }}</strong></p>
      <div v-if="preview.errors?.length" class="table-wrap">
        <table>
          <thead><tr><th>Строка</th><th>Ошибка</th></tr></thead>
          <tbody>
            <tr v-for="(er, i) in preview.errors" :key="i"><td>{{ er.row }}</td><td>{{ er.message }}</td></tr>
          </tbody>
        </table>
      </div>
      <p v-if="preview.validRows === 0" class="muted">Нет корректных строк для импорта.</p>
    </div>

    <div v-if="result" class="panel">
      <h2>Импорт выполнен</h2>
      <p>
        Создано: <strong>{{ result.created ?? 0 }}</strong>, обновлено: <strong>{{ result.updated ?? 0 }}</strong>,
        пропущено: <strong>{{ result.skipped ?? 0 }}</strong>
      </p>
    </div>
  </section>
</template>
