<script setup>
import { computed } from 'vue'

const props = defineProps({
  page: { type: Number, default: 0 },
  size: { type: Number, default: 20 },
  total: { type: Number, default: 0 },
  sizes: { type: Array, default: () => [10, 20, 50, 100] }
})
const emit = defineEmits(['update:page', 'update:size'])

const pages = computed(() => Math.max(1, Math.ceil(props.total / props.size)))
const from = computed(() => (props.total === 0 ? 0 : props.page * props.size + 1))
const to = computed(() => Math.min(props.total, (props.page + 1) * props.size))
</script>

<template>
  <div class="pager">
    <span class="pager-info">{{ from }}–{{ to }} из {{ total }}</span>
    <div class="pager-controls">
      <select :value="size" @change="emit('update:size', Number($event.target.value))" aria-label="Размер страницы">
        <option v-for="s in sizes" :key="s" :value="s">{{ s }} на странице</option>
      </select>
      <button class="btn btn-ghost btn-sm" :disabled="page <= 0" @click="emit('update:page', page - 1)">Назад</button>
      <span>{{ page + 1 }} / {{ pages }}</span>
      <button class="btn btn-ghost btn-sm" :disabled="page + 1 >= pages" @click="emit('update:page', page + 1)">Вперёд</button>
    </div>
  </div>
</template>
