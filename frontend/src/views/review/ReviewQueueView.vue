<script setup>
/**
 * 复习队列（接口 #28/#29）：概览 + 未来 7 天分布 + 一键重建（文档 9.5/12.5）
 */
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { rebuildQueue, reviewSummary } from '@/api/study'
import { useStudyStore } from '@/stores/study'
import { toast } from '@/utils/toast'

const router = useRouter()
const study = useStudyStore()

const summary = ref(null)
const loading = ref(true)
const rebuilding = ref(false)
const starting = ref(false)

async function load() {
  loading.value = true
  try {
    summary.value = await reviewSummary()
  } finally {
    loading.value = false
  }
}

async function rebuild() {
  rebuilding.value = true
  try {
    const vo = await rebuildQueue()
    summary.value = vo
    toast.success(vo?.queueRebuilt ? '队列与库不一致，已自动重建' : '队列状态健康，无需重建')
  } finally {
    rebuilding.value = false
  }
}

async function startReview() {
  starting.value = true
  try {
    const res = await study.start('REVIEW')
    if (res.empty) {
      toast.info('暂无到期复习')
      await load()
      return
    }
    router.push('/study/review')
  } catch {
    // 错误提示由请求层统一处理
  } finally {
    starting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page stagger">
    <div class="page-head">
      <div>
        <h1 class="page-title">复习队列</h1>
        <p class="page-desc">到期的词按 SM-2 计划排队，先到先复习</p>
      </div>
      <button class="btn btn--outlined" :disabled="rebuilding || loading" @click="rebuild">
        {{ rebuilding ? '重建中…' : '重建队列' }}
      </button>
    </div>

    <div v-if="loading" class="stat-grid">
      <div class="skeleton" style="height: 110px"></div>
      <div class="skeleton" style="height: 110px"></div>
      <div class="skeleton" style="height: 110px"></div>
    </div>

    <template v-else-if="summary">
      <div class="stat-grid">
        <div class="card stat">
          <span class="stat__label">待复习</span>
          <b class="stat__num" :class="{ 'stat__num--hot': summary.pending > 0 }">{{ summary.pending }}</b>
        </div>
        <div class="card stat">
          <span class="stat__label">已逾期</span>
          <b class="stat__num" :class="{ 'stat__num--hot': summary.overdue > 0 }">{{ summary.overdue }}</b>
        </div>
        <div class="card stat">
          <span class="stat__label">今日已复习 / 上限</span>
          <b class="stat__num">{{ summary.reviewedToday }}<small> / {{ summary.dailyLimit }}</small></b>
        </div>
      </div>

      <!-- 未来 7 天分布 -->
      <div class="card upcoming mt-4">
        <h3 class="upcoming__title">未来 7 天到期分布</h3>
        <div class="upcoming__bars" v-if="summary.upcoming?.length">
          <div v-for="b in summary.upcoming" :key="b.dueDate" class="upcoming__col">
            <span class="upcoming__val num">{{ b.count }}</span>
            <div class="upcoming__track">
              <div class="upcoming__fill" :style="{
                height: Math.min(100, (b.count / Math.max(1, ...summary.upcoming.map((x) => x.count))) * 100) + '%',
              }"></div>
            </div>
            <span class="tiny">{{ (b.dueDate || '').slice(5) }}</span>
          </div>
        </div>
        <p v-else class="tiny mt-3">暂无排期</p>
      </div>

      <div class="row mt-6">
        <button class="btn btn--primary btn--lg" :disabled="starting || !summary.pending" @click="startReview">
          {{ starting ? '取词中…' : summary.pending > 0 ? `开始复习（${summary.pending} 词待用）` : '暂无到期复习' }}
        </button>
        <span class="tiny" v-if="summary.queueRebuilt !== undefined && summary.queueRebuilt">
          本次查询触发过队列修复
        </span>
      </div>
    </template>
  </div>
</template>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--sp-4);
}
.stat {
  padding: var(--sp-5) var(--sp-6);
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.stat__label {
  font-size: 12.5px;
  color: var(--text-3);
}
.stat__num {
  font-family: var(--font-display);
  font-size: 34px;
  line-height: 1;
  color: var(--text-1);
}
.stat__num small {
  font-size: 14px;
  color: var(--text-3);
}
.stat__num--hot {
  color: var(--c-primary-strong);
}
.upcoming {
  padding: var(--sp-5) var(--sp-6);
}
.upcoming__title {
  font-size: 15px;
  font-weight: 700;
  margin-bottom: var(--sp-4);
}
.upcoming__bars {
  display: flex;
  gap: var(--sp-3);
}
.upcoming__col {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}
.upcoming__val {
  font-size: 13px;
  font-weight: 700;
  color: var(--c-primary-strong);
}
.upcoming__track {
  width: 100%;
  max-width: 52px;
  height: 72px;
  background: var(--surface-2);
  border-radius: 10px;
  display: flex;
  align-items: flex-end;
  overflow: hidden;
}
.upcoming__fill {
  width: 100%;
  background: var(--grad-primary);
  border-radius: 10px 10px 0 0;
  min-height: 3px;
  transition: height var(--dur-mid) var(--ease-standard);
}
@media (max-width: 680px) {
  .stat-grid {
    grid-template-columns: 1fr;
  }
}
</style>
