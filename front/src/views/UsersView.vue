<script setup>
import { reactive, ref, computed, onMounted, watch } from 'vue'
import Modal from '../components/Modal.vue'
import Pagination from '../components/Pagination.vue'
import { usersApi } from '../api/services'
import { ROLE_LIST } from '../api/endpoints'
import { ROLE_LABELS, describeError, pageOf } from '../format'

const items = ref([])
const total = ref(0)
const paging = reactive({ page: 0, size: 20 })
const error = ref('')
const modal = ref(undefined)
const form = reactive({ name: '', username: '', role: 'USER', active: true })
const formError = ref('')
const secret = ref(null)

const valid = computed(() => form.name.trim() && form.username.trim())

async function load() {
  error.value = ''
  try {
    const p = pageOf(await usersApi.list({ page: paging.page, size: paging.size }))
    items.value = p.items
    total.value = p.total
  } catch (e) {
    error.value = describeError(e)
  }
}

function open(user) {
  modal.value = user
  Object.assign(form, {
    name: user?.name ?? '',
    username: user?.username ?? '',
    role: user?.role ?? 'USER',
    active: user?.active ?? true
  })
  formError.value = ''
}

async function save() {
  if (!valid.value) return
  formError.value = ''
  const body = { name: form.name.trim(), username: form.username.trim(), role: form.role, active: form.active }
  try {
    if (modal.value) {
      await usersApi.update(modal.value.id, body)
    } else {
      const created = await usersApi.create(body)
      if (created?.temporaryPassword) secret.value = { username: body.username, password: created.temporaryPassword }
    }
    modal.value = undefined
    await load()
  } catch (e) {
    formError.value = describeError(e)
  }
}

async function reset(user) {
  if (!confirm(`Сбросить пароль пользователя ${user.username}?`)) return
  try {
    const res = await usersApi.resetPassword(user.id)
    secret.value = { username: user.username, password: res.temporaryPassword }
  } catch (e) {
    error.value = describeError(e)
  }
}

watch(() => [paging.page, paging.size], load)
onMounted(load)
</script>

<template>
  <section>
    <header class="page-head">
      <h1>Пользователи</h1>
      <button class="btn" @click="open(null)">Добавить пользователя</button>
    </header>
    <p v-if="error" class="error" role="alert">{{ error }}</p>

    <div v-if="secret" class="panel secret">
      <p>Временный пароль для <strong>{{ secret.username }}</strong>. Он показывается один раз:</p>
      <code>{{ secret.password }}</code>
      <button class="btn btn-ghost btn-sm" @click="secret = null">Закрыть</button>
    </div>

    <div class="table-wrap">
      <table>
        <thead><tr><th>Имя</th><th>Логин</th><th>Роль</th><th>Статус</th><th></th></tr></thead>
        <tbody>
          <tr v-for="u in items" :key="u.id" :class="{ archived: !u.active }">
            <td>{{ u.name }}</td>
            <td>{{ u.username }}</td>
            <td>{{ ROLE_LABELS[u.role] || u.role }}</td>
            <td><span class="badge" :class="u.active ? 's-RUNNING' : 's-STOPPED'">{{ u.active ? 'Активен' : 'Отключён' }}</span></td>
            <td class="row-actions">
              <button class="btn btn-ghost btn-sm" @click="open(u)">Изменить</button>
              <button class="btn btn-ghost btn-sm" @click="reset(u)">Сбросить пароль</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <Pagination v-model:page="paging.page" v-model:size="paging.size" :total="total" />

    <Modal v-if="modal !== undefined" :title="modal ? 'Изменить пользователя' : 'Новый пользователь'" @close="modal = undefined">
      <form class="form-grid" @submit.prevent="save" novalidate>
        <label class="field full"><span>Имя</span><input v-model="form.name" type="text" /></label>
        <label class="field"><span>Логин</span><input v-model="form.username" type="text" autocomplete="off" /></label>
        <label class="field">
          <span>Роль</span>
          <select v-model="form.role">
            <option v-for="r in ROLE_LIST" :key="r" :value="r">{{ ROLE_LABELS[r] }}</option>
          </select>
        </label>
        <label class="check full"><input v-model="form.active" type="checkbox" /><span>Учётная запись активна</span></label>
        <p v-if="formError" class="error full" role="alert">{{ formError }}</p>
        <div class="actions full">
          <button class="btn btn-ghost" type="button" @click="modal = undefined">Отмена</button>
          <button class="btn" type="submit" :disabled="!valid">Сохранить</button>
        </div>
      </form>
    </Modal>
  </section>
</template>
