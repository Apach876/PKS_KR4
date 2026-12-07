<script setup>
defineProps({ title: String, width: { type: String, default: '520px' } })
const emit = defineEmits(['close'])
</script>

<template>
  <div class="overlay" @mousedown.self="emit('close')" @keydown.esc="emit('close')">
    <div class="modal" role="dialog" aria-modal="true" :style="{ maxWidth: width }">
      <header class="modal-head">
        <h2>{{ title }}</h2>
        <button class="btn btn-ghost btn-sm" type="button" @click="emit('close')" aria-label="Закрыть">✕</button>
      </header>
      <div class="modal-body"><slot /></div>
    </div>
  </div>
</template>
