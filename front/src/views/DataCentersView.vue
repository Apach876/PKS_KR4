<script setup>
import { reactive, ref, onMounted } from 'vue'
import Modal from '../components/Modal.vue'
import { dataCentersApi } from '../api/services'
import { auth } from '../auth'
import { describeError } from '../format'

const items = ref([])
const error = ref('')
const modal = ref(undefined)
const form = reactive({ name: '', location: '' })
const formError = ref('')

async function load() {
  error.value = ''
  try {
    const data = await dataCentersApi.list({ size: 100 })
    items.value = Array.isArray(data) ? data : data?.content ?? []
  } catch (e) {
    error.value = describeError(e)
  }
}

function open(item) {
  modal.value = item
  form.name = item?.name ?? ''
  form.location = item?.location ?? ''
  formError.value = ''
}

async function save() {
  if (!form.name.trim()) return
  formError.value = ''
  const body = { name: form.name.trim(), location: form.location.trim(), active: modal.value ? modal.value.active : true }
  try {
    if (modal.value) await dataCentersApi.update(modal.value.id, body)
    else await dataCentersApi.create(body)
    modal.value = undefined
    await load()
  } catch (e) {
    formError.value = describeError(e)
  }
}

async function toggle(item) {
  try {
    await dataCentersApi.update(item.id, { name: item.name, location: item.location, active: !item.active })
    await load()
  } catch (e) {
    error.value = describeError(e)
  }
}

onMounted(load)
</script>

<template>
  <section>
    <header class="page-head">
      <h1>Дата-центры</h1>
      <button v-if="auth.isAdmin.value" class="btn" @click="open(null)">Добавить дата-центр</button>
    </header>
    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <div class="table-wrap">
      <table>
        <thead>
          <tr><th>Название</th><th>Расположение</th><th>Статус</th><th></th></tr>
        </thead>
        <tbody>
          <tr v-if="!items.length"><td colspan="4" class="empty">Дата-центров пока нет.</td></tr>
          <tr v-for="c in items" :key="c.id" :class="{ archived: !c.active }">
            <td>{{ c.name }}</td>
            <td>{{ c.location }}</td>
            <td><span class="badge" :class="c.active ? 's-RUNNING' : 's-STOPPED'">{{ c.active ? 'Включён' : 'Отключён' }}</span></td>
            <td class="row-actions">
              <template v-if="auth.isAdmin.value">
                <button class="btn btn-ghost btn-sm" @click="open(c)">Изменить</button>
                <button class="btn btn-ghost btn-sm" @click="toggle(c)">{{ c.active ? 'Отключить' : 'Включить' }}</button>
              </template>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <Modal v-if="modal !== undefined" :title="modal ? 'Изменить дата-центр' : 'Новый дата-центр'" @close="modal = undefined">
      <form class="form-grid" @submit.prevent="save" novalidate>
        <label class="field full"><span>Название</span><input v-model="form.name" type="text" /></label>
        <label class="field full"><span>Расположение</span><input v-model="form.location" type="text" /></label>
        <p v-if="formError" class="error full" role="alert">{{ formError }}</p>
        <div class="actions full">
          <button class="btn btn-ghost" type="button" @click="modal = undefined">Отмена</button>
          <button class="btn" type="submit" :disabled="!form.name.trim()">Сохранить</button>
        </div>
      </form>
    </Modal>
  </section>
</template>
