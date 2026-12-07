<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { auth } from '../auth'

const router = useRouter()
const username = ref('')
const password = ref('')
const error = ref('')
const loading = ref(false)

const canSubmit = computed(() => username.value.trim() && password.value && !loading.value)

async function submit() {
  if (!canSubmit.value) return
  error.value = ''
  loading.value = true
  try {
    await auth.login(username.value.trim(), password.value)
    router.push(auth.mustChangePassword.value ? { name: 'change-password' } : { name: 'vps' })
  } catch (e) {
    error.value = e.status === 429 ? 'Слишком много попыток входа. Подождите и повторите.' : e.message
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="auth-page">
    <form class="auth-card" @submit.prevent="submit" novalidate>
      <h1>Вход</h1>
      <label class="field">
        <span>Логин</span>
        <input v-model="username" type="text" autocomplete="username" autofocus />
      </label>
      <label class="field">
        <span>Пароль</span>
        <input v-model="password" type="password" autocomplete="current-password" />
      </label>
      <p v-if="error" class="error" role="alert">{{ error }}</p>
      <button class="btn" type="submit" :disabled="!canSubmit">{{ loading ? 'Входим…' : 'Войти' }}</button>
    </form>
  </main>
</template>
