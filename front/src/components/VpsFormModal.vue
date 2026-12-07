<script setup>
import { reactive, ref, computed, onMounted } from 'vue'
import Modal from './Modal.vue'
import TagInput from './TagInput.vue'
import { vpsApi, dataCentersApi } from '../api/services'
import { OS_LIST, STATUS_LIST } from '../api/endpoints'
import { STATUS_LABELS, describeError, pageOf } from '../format'

const props = defineProps({ vps: { type: Object, default: null } })
const emit = defineEmits(['close', 'saved'])

const editing = computed(() => !!props.vps)
const centers = ref([])
const error = ref('')
const loading = ref(false)

const form = reactive({
  externalId: props.vps?.externalId ?? '',
  name: props.vps?.name ?? '',
  os: props.vps?.os ?? OS_LIST[0],
  status: props.vps?.status ?? STATUS_LIST[1],
  coreCount: props.vps?.coreCount ?? 1,
  backupEnabled: props.vps?.backupEnabled ?? false,
  dataCenterId: props.vps?.dataCenter?.id ?? '',
  tags: [...(props.vps?.tags ?? [])]
})

const valid = computed(() => form.externalId.trim() && form.name.trim() && form.dataCenterId && form.coreCount >= 1)

onMounted(async () => {
  try {
    const data = await dataCentersApi.list({ activeOnly: true, size: 100 })
    centers.value = Array.isArray(data) ? data : pageOf(data).items
    if (editing.value && props.vps.dataCenter && !centers.value.some((c) => c.id === props.vps.dataCenter.id)) {
      centers.value.push(props.vps.dataCenter)
    }
  } catch (e) {
    error.value = describeError(e)
  }
})

async function submit() {
  if (!valid.value || loading.value) return
  loading.value = true
  error.value = ''
  const body = {
    externalId: form.externalId.trim(),
    name: form.name.trim(),
    os: form.os,
    status: form.status,
    coreCount: Number(form.coreCount),
    backupEnabled: form.backupEnabled,
    dataCenterId: form.dataCenterId,
    tags: form.tags
  }
  try {
    const saved = editing.value
      ? await vpsApi.update(props.vps.id, { ...body, version: props.vps.version })
      : await vpsApi.create(body)
    emit('saved', saved)
  } catch (e) {
    error.value = describeError(e)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <Modal :title="editing ? 'Изменить сервер' : 'Новый сервер'" @close="emit('close')">
    <form class="form-grid" @submit.prevent="submit" novalidate>
      <label class="field">
        <span>Внешний код</span>
        <input v-model="form.externalId" type="text" />
      </label>
      <label class="field">
        <span>Название</span>
        <input v-model="form.name" type="text" />
      </label>
      <label class="field">
        <span>ОС</span>
        <select v-model="form.os">
          <option v-for="o in OS_LIST" :key="o" :value="o">{{ o }}</option>
        </select>
      </label>
      <label class="field">
        <span>Статус</span>
        <select v-model="form.status">
          <option v-for="s in STATUS_LIST" :key="s" :value="s">{{ STATUS_LABELS[s] }}</option>
        </select>
      </label>
      <label class="field">
        <span>Число ядер</span>
        <input v-model.number="form.coreCount" type="number" min="1" max="256" />
      </label>
      <label class="field">
        <span>Дата-центр</span>
        <select v-model="form.dataCenterId">
          <option value="" disabled>Выберите</option>
          <option v-for="c in centers" :key="c.id" :value="c.id">{{ c.name }}</option>
        </select>
      </label>
      <label class="check full">
        <input v-model="form.backupEnabled" type="checkbox" />
        <span>Резервное копирование включено</span>
      </label>
      <div class="field full">
        <span>Теги</span>
        <TagInput v-model="form.tags" />
      </div>
      <p v-if="error" class="error full" role="alert">{{ error }}</p>
      <div class="actions full">
        <button class="btn btn-ghost" type="button" @click="emit('close')">Отмена</button>
        <button class="btn" type="submit" :disabled="!valid || loading">
          {{ loading ? 'Сохраняем…' : 'Сохранить' }}
        </button>
      </div>
    </form>
  </Modal>
</template>
