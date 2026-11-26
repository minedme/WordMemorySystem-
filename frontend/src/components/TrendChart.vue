<script setup>
/**
 * 趋势图（近 N 天新词/复习数）：纯 SVG 分组柱，不引图表库。
 * points: [{date:'2026-11-20', newCount, reviewCount}]
 */
import { computed } from 'vue'

const props = defineProps({
  points: { type: Array, default: () => [] },
  height: { type: Number, default: 190 },
})

const W = 720
const PAD = { top: 14, right: 8, bottom: 26, left: 8 }

const maxVal = computed(() => {
  const m = Math.max(1, ...props.points.map((p) => Math.max(p.newCount, p.reviewCount)))
  return Math.ceil(m / 5) * 5
})

const innerW = W - PAD.left - PAD.right
const innerH = computed(() => props.height - PAD.top - PAD.bottom)

const bars = computed(() => {
  const n = Math.max(props.points.length, 1)
  const slot = innerW / n
  const bw = Math.min(14, slot * 0.32)
  return props.points.map((p, i) => {
    const cx = PAD.left + slot * i + slot / 2
    const hn = (p.newCount / maxVal.value) * innerH.value
    const hr = (p.reviewCount / maxVal.value) * innerH.value
    return {
      ...p,
      xNew: cx - bw - 1.5,
      xRev: cx + 1.5,
      w: bw,
      yNew: PAD.top + innerH.value - hn,
      hNew: Math.max(hn, p.newCount > 0 ? 3 : 0),
      yRev: PAD.top + innerH.value - hr,
      hRev: Math.max(hr, p.reviewCount > 0 ? 3 : 0),
      label: p.date.slice(5).replace('-', '/'),
      showLabel: n <= 14 || i % Math.ceil(n / 12) === 0 || i === n - 1,
    }
  })
})

const gridLines = computed(() => {
  const step = maxVal.value / 4
  return [1, 2, 3].map((i) => ({
    y: PAD.top + innerH.value - (step * i * innerH.value) / maxVal.value,
    v: Math.round(step * i),
  }))
})
</script>

<template>
  <div class="trend">
    <svg :viewBox="`0 0 ${W} ${height}`" class="trend__svg" role="img" aria-label="学习趋势图">
      <g v-for="(l, i) in gridLines" :key="i">
        <line :x1="PAD.left" :x2="W - PAD.right" :y1="l.y" :y2="l.y" stroke="#eef2f5" stroke-dasharray="3 4" />
        <text :x="W - PAD.right" :y="l.y - 3" text-anchor="end" class="trend__tick">{{ l.v }}</text>
      </g>
      <g v-for="(b, i) in bars" :key="i">
        <rect :x="b.xNew" :y="b.yNew" :width="b.w" :height="b.hNew" rx="3" class="trend__new" />
        <rect :x="b.xRev" :y="b.yRev" :width="b.w" :height="b.hRev" rx="3" class="trend__rev" />
        <text v-if="b.showLabel" :x="(b.xNew + b.xRev + b.w) / 2" :y="height - 8" text-anchor="middle" class="trend__tick">
          {{ b.label }}
        </text>
      </g>
    </svg>
    <div class="trend__legend">
      <span><i class="dot trend__new"></i>新词</span>
      <span><i class="dot trend__rev"></i>复习</span>
    </div>
  </div>
</template>

<style scoped>
.trend__svg {
  width: 100%;
  height: auto;
  display: block;
}
.trend__new {
  fill: var(--c-primary);
}
.trend__rev { fill: #7dd8ea; }
.trend__tick {
  font-size: 10px;
  fill: var(--text-3);
  font-family: var(--font-display);
}
.trend__legend {
  display: flex;
  gap: var(--sp-5);
  justify-content: center;
  font-size: 12px;
  color: var(--text-2);
  padding-top: 6px;
}
.trend__legend span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.dot {
  width: 10px;
  height: 10px;
  border-radius: 3px;
  display: inline-block;
}
</style>
