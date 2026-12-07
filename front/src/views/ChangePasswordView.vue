<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { auth } from '../auth'

const router = useRouter()
const current = ref('')
const next = ref('')
const confirm = ref('')
const error = ref('')
const loading = ref(false)

const forced = computed(() => auth.mustChangePassword.value)
const mismatch = computed(() => confirm.value && next.value !== confirm.value)
const canSubmit = computed(() => current.value && next.value && confirm.value && !mismatch.value && !loading.value)

async function submit() {
  if (!canSubmit.value) return
  error.value = ''
  loading.value = true
  try {
    await auth.changePassword(current.value, next.value)
    router.push({ name: 'vps' })
  } catch (e) {
    error.value = e.fieldErrors.length ? e.fieldErrors.map((f) => f.message).join('. ') : e.message
  } finally {
    loading.value = false
  }
}

async function logout() {
  await auth.logout()
  router.push({ name: 'login' })
}
</script>

<template>
  <main class="auth-page">
    <form class="auth-card" @submit.prevent="submit" novalidate>
      <h1>Смена пароля</h1>
      <p v-if="forced" class="muted">Вы вошли с временным паролем. Задайте новый, чтобы продолжить.</p>
      <label class="field">
        <span>Текущий пароль</span>
        <input v-model="current" type="password" autocomplete="current-password" autofocus />
      </label>
      <label class="field">
        <span>Новый пароль</span>
        <input v-model="next" type="password" autocomplete="new-password" />
      </label>
      <label class="field">
        <span>Повторите новый пароль</span>
        <input v-model="confirm" type="password" autocomplete="new-password" />
        <small v-if="mismatch" class="hint-error">Пароли не совпадают</small>
      </label>
      <p v-if="error" class="error" role="alert">{{ error }}</p>
      <button class="btn" type="submit" :disabled="!canSubmit">{{ loading ? 'Сохраняем…' : 'Сохранить пароль' }}</button>
      <button v-if="forced" class="btn btn-ghost" type="button" @click="logout">Выйти</button>
      <button v-else class="btn btn-ghost" type="button" @click="router.back()">Отмена</button>
    </form>
  </main>
</template>
