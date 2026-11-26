<script setup>
/** 保持率五桶横条（文档 9.7：五个桶总是全部返回，横轴固定） */
import { computed } from 'vue'

const props = defineProps({
  buckets: { type: Array, default: () => [] },
})

const rows = computed(() =>
  props.buckets.map((b) => ({
    ...b,
    pct: Number(b.accuracy || 0),
    total: b.totalCount || 0,
    label: `${b.bucket} 间隔`,
  })),
)
</script>

<template>
  <div class="ret">
    <div v-for="r in rows" :key="r.bucket" class="ret__row">
      <span class="ret__label">{{ r.label }}</span>
      <div class="bar ret__bar">
        <div class="bar__fill" :style="{ width: r.pct + '%' }"></div>
      </div>
      <span class="ret__pct num">{{ r.pct }}%</span>
      <span class="ret__count tiny num">{{ r.total }} 题</span>
    </div>
    <div v-if="!rows.length" class="tiny mt-3">暂无答题数据</div>
  </div>
</template>

<style scoped>
.ret__row {
  display: grid;
  grid-template-columns: 70px 1fr 48px 52px;
  align-items: center;
  gap: var(--sp-3);
  padding: 7px 0;
}
.ret__label {
  font-size: 12.5px;
  color: var(--text-2);
  white-space: nowrap;
}
.ret__bar {
  height: 10px;
}
.ret__pct {
  font-size: 13px;
  font-weight: 700;
  color: var(--c-primary-strong);
  text-align: right;
}
.ret__count {
  text-align: right;
}
</style>
