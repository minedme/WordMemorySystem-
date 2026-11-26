<script setup>
/**
 * 统计中心（接口 #36-#38 + #34/#35）：总览卡 + 趋势图 + 保持率 + 打卡月历
 */
import { onMounted, ref } from 'vue'
import { checkIn, statsOverview, statsRetention, statsTrend } from '@/api/social'
import CheckInCalendar from '@/components/CheckInCalendar.vue'
import RetentionBars from '@/components/RetentionBars.vue'
import TrendChart from '@/components/TrendChart.vue'
import { toast } from '@/utils/toast'

const DAYS = [7, 14, 30, 90]
const overview = ref(null)
const trend = ref([])
const retention = ref([])
const trendDays = ref(7)
const loading = ref(true)
const checking = ref(false)

async function loadTrend() {
  trend.value = (await statsTrend(trendDays.value)) || []
}

async function doCheckIn() {
  checking.value = true
  try {
    const res = await checkIn()
    toast.success(res?.alreadyChecked ? '今天已经打过卡啦' : '打卡成功，继续保持！')
  } finally {
    checking.value = false
  }
}

onMounted(async () => {
  try {
    const [ov, ret] = await Promise.all([statsOverview(), statsRetention()])
    overview.value = ov
    retention.value = ret || []
    await loadTrend()
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page stagger">
    <div class="page-head">
      <div>
        <h1 class="page-title">统计中心</h1>
        <p class="page-desc">看见自己的进步曲线</p>
      </div>
      <button class="btn btn--primary" :disabled="checking" @click="doCheckIn">
        {{ checking ? '打卡中…' : '今日打卡' }}
      </button>
    </div>

    <!-- 总览 -->
    <div v-if="loading" class="ov-grid">
      <div class="skeleton" style="height: 118px"></div>
      <div class="skeleton" style="height: 118px"></div>
      <div class="skeleton" style="height: 118px"></div>
      <div class="skeleton" style="height: 118px"></div>
    </div>
    <div v-else-if="overview" class="ov-grid">
      <div class="card ov" style="background: var(--grad-btn); color: #fff">
        <span class="ov__label" style="color: rgba(255,255,255,.8)">已学单词</span>
        <b class="ov__num">{{ overview.learned }}</b>
        <span class="tiny" style="color: rgba(255,255,255,.75)">正确率 {{ overview.accuracy ?? 0 }}%</span>
      </div>
      <div class="card ov">
        <span class="ov__label">已掌握</span>
        <b class="ov__num">{{ overview.mastered }}</b>
        <span class="tiny">间隔 ≥ 21 天且连对 ≥ 5 次</span>
      </div>
      <div class="card ov">
        <span class="ov__label">学习中</span>
        <b class="ov__num">{{ overview.learning }}</b>
        <span class="tiny">仍在复习周期内</span>
      </div>
      <div class="card ov">
        <span class="ov__label">今日到期</span>
        <b class="ov__num" :class="{ 'hot': overview.dueToday > 0 }">{{ overview.dueToday }}</b>
        <span class="tiny">
          <router-link to="/review" style="color: var(--c-primary-strong); font-weight: 600">去复习 →</router-link>
        </span>
      </div>
    </div>

    <!-- 趋势 -->
    <div class="card chart-card mt-4">
      <div class="row row--between mb-4 wrap">
        <h3 class="sec">学习趋势</h3>
        <div class="row" style="gap: 6px">
          <button v-for="d in DAYS" :key="d" class="chip" :class="{ 'chip--on': trendDays === d }"
            @click="trendDays = d; loadTrend()">
            {{ d }} 天
          </button>
        </div>
      </div>
      <TrendChart :points="trend" />
    </div>

    <div class="two-col mt-4">
      <!-- 保持率 -->
      <div class="card" style="padding: var(--sp-6)">
        <h3 class="sec mb-4">记忆保持率</h3>
        <p class="tiny mb-4">按当前复习间隔分桶的历史正确率</p>
        <RetentionBars :buckets="retention" />
      </div>
      <!-- 打卡月历 -->
      <CheckInCalendar />
    </div>
  </div>
</template>

<style scoped>
.ov-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--sp-4);
}
.ov {
  padding: var(--sp-5) var(--sp-6);
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.ov__label {
  font-size: 12.5px;
  color: var(--text-3);
}
.ov__num {
  font-family: var(--font-display);
  font-size: 34px;
  line-height: 1;
}
.ov__num.hot {
  color: var(--c-primary-strong);
}
.chart-card {
  padding: var(--sp-6);
}
.sec {
  font-size: 15px;
  font-weight: 700;
}
.two-col {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: var(--sp-4);
  align-items: start;
}
@media (max-width: 960px) {
  .ov-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .two-col {
    grid-template-columns: 1fr;
  }
}
</style>
