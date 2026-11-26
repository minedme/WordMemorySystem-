<script setup>
defineProps({
  icon: { type: String, default: '📭' },
  title: { type: String, required: true },
  desc: { type: String, default: '' },
})
</script>

<template>
  <div class="empty">
    <div class="empty__icon">{{ icon }}</div>
    <div class="empty__title">{{ title }}</div>
    <div v-if="desc" class="tiny">{{ desc }}</div>
    <div class="mt-4"><slot /></div>
  </div>
</template>
