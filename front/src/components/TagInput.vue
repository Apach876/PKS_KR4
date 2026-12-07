<script setup>
import { ref } from 'vue'

const props = defineProps({ modelValue: { type: Array, default: () => [] } })
const emit = defineEmits(['update:modelValue'])
const draft = ref('')

function add() {
  const value = draft.value.trim().replace(/,$/, '')
  draft.value = ''
  if (!value || props.modelValue.includes(value)) return
  emit('update:modelValue', [...props.modelValue, value])
}

function remove(tag) {
  emit('update:modelValue', props.modelValue.filter((t) => t !== tag))
}
</script>

<template>
  <div class="tag-input">
    <span v-for="tag in modelValue" :key="tag" class="tag">
      {{ tag }}
      <button type="button" @click="remove(tag)" :aria-label="`Убрать тег ${tag}`">✕</button>
    </span>
    <input
      v-model="draft"
      placeholder="Добавить тег"
      @keydown.enter.prevent="add"
      @keydown.,.prevent="add"
      @blur="add"
    />
  </div>
</template>
