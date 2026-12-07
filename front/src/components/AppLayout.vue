<script setup>
import { RouterLink, RouterView, useRouter } from 'vue-router'
import { auth } from '../auth'

const router = useRouter()

async function logout() {
  await auth.logout()
  router.push({ name: 'login' })
}

const roleLabels = { USER: 'Просмотр', SUPPORT: 'Редактирование', ADMIN: 'Администратор' }
</script>

<template>
  <div class="shell">
    <aside class="sidebar">
      <div class="brand">dataCenter</div>
      <nav>
        <RouterLink :to="{ name: 'vps' }">Серверы</RouterLink>
        <RouterLink v-if="auth.canEdit.value" :to="{ name: 'import' }">Импорт CSV</RouterLink>
        <RouterLink :to="{ name: 'data-centers' }">Дата-центры</RouterLink>
        <RouterLink :to="{ name: 'analytics' }">Аналитика</RouterLink>
        <template v-if="auth.isAdmin.value">
          <RouterLink :to="{ name: 'users' }">Пользователи</RouterLink>
          <RouterLink :to="{ name: 'audit' }">Аудит</RouterLink>
        </template>
      </nav>
      <div class="sidebar-foot">
        <div class="who">{{ auth.state.user?.name || auth.state.user?.username }}</div>
        <div class="role">{{ roleLabels[auth.role.value] || auth.role.value }}</div>
        <RouterLink class="link-sm" :to="{ name: 'change-password' }">Сменить пароль</RouterLink>
        <button class="btn btn-ghost btn-sm" @click="logout">Выйти</button>
      </div>
    </aside>
    <main class="main"><RouterView /></main>
  </div>
</template>
