import { createRouter, createWebHistory } from 'vue-router'
import { auth } from './auth'
import { setAuthLostHandler } from './api/client'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: () => import('./views/LoginView.vue'), meta: { guest: true } },
    {
      path: '/change-password',
      name: 'change-password',
      component: () => import('./views/ChangePasswordView.vue'),
      meta: { auth: true, bare: true }
    },
    {
      path: '/',
      component: () => import('./components/AppLayout.vue'),
      meta: { auth: true },
      children: [
        { path: '', redirect: { name: 'vps' } },
        { path: 'vps', name: 'vps', component: () => import('./views/VpsListView.vue') },
        { path: 'vps/:id', name: 'vps-detail', component: () => import('./views/VpsDetailView.vue'), props: true },
        { path: 'import', name: 'import', component: () => import('./views/ImportView.vue'), meta: { edit: true } },
        { path: 'data-centers', name: 'data-centers', component: () => import('./views/DataCentersView.vue') },
        { path: 'analytics', name: 'analytics', component: () => import('./views/AnalyticsView.vue') },
        { path: 'admin/users', name: 'users', component: () => import('./views/UsersView.vue'), meta: { admin: true } },
        { path: 'admin/audit', name: 'audit', component: () => import('./views/AuditView.vue'), meta: { admin: true } }
      ]
    },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})

router.beforeEach(async (to) => {
  if (!auth.state.ready) await auth.init()
  const authed = auth.isAuthenticated.value
  const meta = to.matched.reduce((acc, r) => ({ ...acc, ...r.meta }), {})

  if (meta.auth && !authed) return { name: 'login' }
  if (meta.guest && authed) return { name: 'vps' }
  if (authed && auth.mustChangePassword.value && to.name !== 'change-password') return { name: 'change-password' }
  if (authed && !auth.mustChangePassword.value && to.name === 'change-password' && to.query.forced) return { name: 'vps' }
  if (meta.admin && !auth.isAdmin.value) return { name: 'vps' }
  if (meta.edit && !auth.canEdit.value) return { name: 'vps' }
})

setAuthLostHandler(() => {
  auth.clear()
  if (router.currentRoute.value.name !== 'login') router.push({ name: 'login' })
})

export default router
