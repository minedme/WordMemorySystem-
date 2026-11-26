<script setup>
import { computed } from 'vue'

const props = defineProps({
  page: { type: Number, required: true },
  size: { type: Number, required: true },
  total: { type: Number, default: 0 },
})
const emit = defineEmits(['change'])

const pages = computed(() => Math.max(1, Math.ceil(props.total / props.size)))

const items = computed(() => {
  const total = pages.value
  const cur = props.page
  if (total <= 7) return Array.from({ length: total }, (_, i) => i + 1)
  const set = new Set([1, total, cur, cur - 1, cur + 1])
  const list = [...set].filter((n) => n >= 1 && n <= total).sort((a, b) => a - b)
  const out = []
  let prev = 0
  for (const n of list) {
    if (n - prev > 1) out.push('...')
    out.push(n)
    prev = n
  }
  return out
})

function go(p) {
  if (p === '...' || p === props.page || p < 1 || p > pages.value) return
  emit('change', p)
}
</script>

<template>
  <div v-if="pages > 1" class="pager">
    <button class="pager__btn" :disabled="page <= 1" @click="go(page - 1)">‹</button>
    <template v-for="(p, i) in items" :key="`${p}-${i}`">
      <span v-if="p === '...'" class="pager__dot">…</span>
      <button v-else class="pager__btn" :class="{ 'pager__btn--on': p === page }" @click="go(p)">
        {{ p }}
      </button>
    </template>
    <button class="pager__btn" :disabled="page >= pages" @click="go(page + 1)">›</button>
    <span class="tiny pager__total">共 {{ total }} 条</span>
  </div>
</template>

<style scoped>
.pager {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: var(--sp-5) 0 var(--sp-2);
}
.pager__btn {
  min-width: 34px;
  height: 34px;
  padding: 0 8px;
  border-radius: 9px;
  font-size: 13.5px;
  color: var(--text-2);
  transition: all var(--dur-fast) ease;
}
.pager__btn:hover:not(:disabled) {
  background: var(--c-primary-soft);
  color: var(--c-primary-strong);
}
.pager__btn--on {
  background: var(--grad-btn);
  color: #fff !important;
  font-weight: 600;
  box-shadow: 0 3px 10px rgba(8, 145, 178, 0.25);
}
.pager__btn:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}
.pager__dot {
  color: var(--text-3);
  padding: 0 2px;
}
.pager__total {
  margin-left: 8px;
}
</style>
