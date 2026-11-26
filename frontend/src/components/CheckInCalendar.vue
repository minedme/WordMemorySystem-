<script setup>
/**
 * 打卡月历（文档 9.7）：整月补全、按数组下标渲染；
 * 月与汇总数据自取，外部只传初始月份。
 */
import { onMounted, ref } from 'vue'
import { checkInCalendar, checkInSummary } from '@/api/social'
import { fmtMonth, shiftMonth } from '@/utils/format'
import { toast } from '@/utils/toast'

const month = ref('')
const days = ref([])
const summary = ref(null)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const [cal, sum] = await Promise.all([checkInCalendar(month.value), checkInSummary()])
    days.value = cal || []
    summary.value = sum
  } finally {
    loading.value = false
  }
}

function shift(delta) {
  month.value = shiftMonth(month.value, delta)
  load()
}

onMounted(() => {
  month.value = days.value.length ? month.value : monthUntilNow()
  load()
})

/** 月历最后一天以今天为界：后端按整月返回，直接用当前月 */
function monthUntilNow() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}

defineExpose({ reload: load })
</script>

<template>
  <div class="cal card">
    <div class="cal__head">
      <button class="cal__nav" aria-label="上一月" @click="shift(-1)">‹</button>
      <div class="cal__month">{{ fmtMonth(month) }}</div>
      <button class="cal__nav" aria-label="下一月" @click="shift(1)">›</button>
    </div>

    <div class="cal__stats" v-if="summary">
      <span class="cal__stat"><b class="num">{{ summary.currentStreak }}</b>连续天数</span>
      <span class="cal__stat"><b class="num">{{ summary.monthDays }}</b>本月</span>
      <span class="cal__stat"><b class="num">{{ summary.totalDays }}</b>累计</span>
    </div>

    <div class="cal__grid-head">
      <span v-for="w in ['日', '一', '二', '三', '四', '五', '六']" :key="w">{{ w }}</span>
    </div>

    <div v-if="loading" class="cal__grid">
      <div v-for="i in 35" :key="i" class="skeleton cal__cell" />
    </div>
    <div v-else class="cal__grid">
      <div v-for="(d, i) in days" :key="i" class="cal__cell" :class="{ 'cal__cell--on': d.checked }">
        <span class="cal__day">{{ Number(d.date.slice(8, 10)) }}</span>
        <span v-if="d.checked" class="cal__dot"></span>
        <span v-else-if="d.newCount + d.reviewCount > 0" class="cal__mini num">{{ d.newCount + d.reviewCount }}</span>
      </div>
    </div>
    <div class="tiny cal__legend">√ 已打卡 · 数字为当日学习量</div>
  </div>
</template>

<style scoped>
.cal {
  padding: var(--sp-5);
}
.cal__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--sp-4);
}
.cal__month {
  font-weight: 700;
  font-size: 15px;
}
.cal__nav {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  color: var(--text-2);
  font-size: 16px;
}
.cal__nav:hover {
  background: var(--c-primary-soft);
  color: var(--c-primary-strong);
}
.cal__stats {
  display: flex;
  gap: var(--sp-5);
  margin-bottom: var(--sp-4);
}
.cal__stat {
  font-size: 12px;
  color: var(--text-3);
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.cal__stat b {
  font-size: 20px;
  color: var(--text-1);
  line-height: 1;
}
.cal__grid-head,
.cal__grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 6px;
}
.cal__grid-head span {
  text-align: center;
  font-size: 12px;
  color: var(--text-3);
  padding-bottom: 4px;
}
.cal__cell {
  aspect-ratio: 1;
  min-height: 38px;
  border-radius: 10px;
  background: var(--surface-2);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  font-size: 12.5px;
  color: var(--text-2);
  position: relative;
}
.cal__cell--on {
  background: var(--grad-btn);
  color: #fff;
  font-weight: 600;
  box-shadow: 0 3px 10px rgba(8, 145, 178, 0.22);
}
.cal__dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.85);
}
.cal__mini {
  font-size: 10px;
  color: var(--c-primary-strong);
}
.cal__cell--on .cal__mini {
  color: rgba(255, 255, 255, 0.9);
}
.cal__legend {
  margin-top: var(--sp-3);
}
</style>
