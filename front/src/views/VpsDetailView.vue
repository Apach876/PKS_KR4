<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, RouterLink } from 'vue-router'
import VpsFormModal from '../components/VpsFormModal.vue'
import { vpsApi, notesApi } from '../api/services'
import { auth } from '../auth'
import { STATUS_LABELS, RISK_LABELS, formatDate, describeError } from '../format'

const props = defineProps({ id: String })
const router = useRouter()

const vps = ref(null)
const notes = ref([])
const error = ref('')
const editing = ref(false)
const newNote = ref('')
const newPinned = ref(false)
const editNote = ref(null)

const sortedNotes = computed(() =>
  [...notes.value].sort((a, b) => Number(b.pinned) - Number(a.pinned) || new Date(b.createdAt) - new Date(a.createdAt))
)

async function load() {
  error.value = ''
  try {
    vps.value = await vpsApi.get(props.id)
    notes.value = (await notesApi.list(props.id)) || []
  } catch (e) {
    error.value = e.status === 404 ? 'Сервер не найден' : describeError(e)
  }
}

async function act(fn) {
  error.value = ''
  try {
    await fn()
    await load()
  } catch (e) {
    error.value = describeError(e)
  }
}

const archive = () => confirm('Архивировать сервер?') && act(() => vpsApi.archive(props.id))
const restore = () => act(() => vpsApi.restore(props.id))

async function removePermanently() {
  if (!confirm('Удалить сервер безвозвратно? Это действие нельзя отменить.')) return
  try {
    await vpsApi.remove(props.id)
    router.push({ name: 'vps' })
  } catch (e) {
    error.value = describeError(e)
  }
}

async function addNote() {
  if (!newNote.value.trim()) return
  await act(async () => {
    await notesApi.create(props.id, { text: newNote.value.trim(), pinned: newPinned.value })
    newNote.value = ''
    newPinned.value = false
  })
}

async function saveNote() {
  const n = editNote.value
  if (!n.text.trim()) return
  await act(async () => {
    await notesApi.update(props.id, n.id, { text: n.text.trim(), pinned: n.pinned })
    editNote.value = null
  })
}

const togglePin = (n) => act(() => notesApi.update(props.id, n.id, { text: n.text, pinned: !n.pinned }))
const removeNote = (n) => confirm('Удалить заметку?') && act(() => notesApi.remove(props.id, n.id))

function onSaved() {
  editing.value = false
  load()
}

onMounted(load)
</script>

<template>
  <section>
    <RouterLink :to="{ name: 'vps' }" class="back">← К списку</RouterLink>
    <p v-if="error" class="error" role="alert">{{ error }}</p>

    <template v-if="vps">
      <header class="page-head">
        <div>
          <h1>{{ vps.name }}</h1>
          <span v-if="vps.archived" class="badge s-ARCHIVED">В архиве</span>
        </div>
        <div v-if="auth.canEdit.value" class="head-actions">
          <button class="btn btn-ghost" @click="editing = true">Изменить</button>
          <button v-if="!vps.archived" class="btn btn-ghost" @click="archive">В архив</button>
          <button v-else class="btn btn-ghost" @click="restore">Восстановить</button>
          <button v-if="auth.isAdmin.value && vps.archived" class="btn btn-danger" @click="removePermanently">Удалить навсегда</button>
        </div>
      </header>

      <dl class="facts">
        <div><dt>Код</dt><dd>{{ vps.externalId }}</dd></div>
        <div><dt>ОС</dt><dd>{{ vps.os }}</dd></div>
        <div><dt>Статус</dt><dd>{{ STATUS_LABELS[vps.status] || vps.status }}</dd></div>
        <div><dt>Ядра</dt><dd>{{ vps.coreCount }}</dd></div>
        <div><dt>Риск</dt><dd>{{ RISK_LABELS[vps.risk] || vps.risk }}</dd></div>
        <div><dt>Резервное копирование</dt><dd>{{ vps.backupEnabled ? 'Включено' : 'Выключено' }}</dd></div>
        <div><dt>Дата-центр</dt><dd>{{ vps.dataCenter?.name }}</dd></div>
        <div><dt>Версия записи</dt><dd>{{ vps.version }}</dd></div>
        <div><dt>Создан</dt><dd>{{ formatDate(vps.createdAt) }}</dd></div>
        <div><dt>Изменён</dt><dd>{{ formatDate(vps.updatedAt) }}</dd></div>
        <div class="wide">
          <dt>Теги</dt>
          <dd>
            <span v-for="t in vps.tags" :key="t" class="tag">{{ t }}</span>
            <span v-if="!vps.tags?.length" class="muted">нет</span>
          </dd>
        </div>
      </dl>

      <h2>Заметки</h2>
      <form v-if="auth.canEdit.value" class="note-form" @submit.prevent="addNote">
        <textarea v-model="newNote" rows="2" placeholder="Новая заметка"></textarea>
        <label class="check"><input v-model="newPinned" type="checkbox" /><span>Закрепить</span></label>
        <button class="btn btn-sm" type="submit" :disabled="!newNote.trim()">Добавить</button>
      </form>

      <p v-if="!notes.length" class="muted">Заметок пока нет.</p>
      <ul class="notes">
        <li v-for="n in sortedNotes" :key="n.id" :class="{ pinned: n.pinned }">
          <template v-if="editNote && editNote.id === n.id">
            <textarea v-model="editNote.text" rows="2"></textarea>
            <label class="check"><input v-model="editNote.pinned" type="checkbox" /><span>Закреплена</span></label>
            <div class="actions">
              <button class="btn btn-ghost btn-sm" @click="editNote = null">Отмена</button>
              <button class="btn btn-sm" @click="saveNote">Сохранить</button>
            </div>
          </template>
          <template v-else>
            <p>{{ n.text }}</p>
            <div class="note-meta">
              <span>{{ n.pinned ? 'Закреплена · ' : '' }}{{ n.author }} · {{ formatDate(n.createdAt) }}</span>
              <span v-if="auth.canEdit.value" class="row-actions">
                <button class="btn btn-ghost btn-sm" @click="togglePin(n)">{{ n.pinned ? 'Открепить' : 'Закрепить' }}</button>
                <button class="btn btn-ghost btn-sm" @click="editNote = { ...n }">Изменить</button>
                <button class="btn btn-ghost btn-sm" @click="removeNote(n)">Удалить</button>
              </span>
            </div>
          </template>
        </li>
      </ul>

      <VpsFormModal v-if="editing" :vps="vps" @close="editing = false" @saved="onSaved" />
    </template>
  </section>
</template>
