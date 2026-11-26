<script setup>
/** 排行榜（接口 #39）：周/月/总榜复用同一接口；未上榜底部固定自己的卡片（文档 9.8/12.5） */
import { onMounted, ref } from 'vue'
import { leaderboard } from '@/api/social'
import EmptyState from '@/components/EmptyState.vue'

const PERIODS = [
  { value: 'WEEK', label: '周榜' },
  { value: 'MONTH', label: '月榜' },
  { value: 'ALL', label: '总榜' },
]

const period = ref('WEEK')
const items = ref([])
const my = ref({ rank: null, score: null })
const loading = ref(true)

const MEDALS = { 1: '🥇', 2: '🥈', 3: '🥉' }

async function load() {
  loading.value = true
  try {
    const vo = await leaderboard({ period: period.value, limit: 50 })
    items.value = vo?.items || []
    my.value = { rank: vo?.myRank ?? null, score: vo?.myScore ?? null }
  } finally {
    loading.value = false
  }
}

function pick(p) {
  period.value = p
  load()
}

onMounted(load)
</script>

<template>
  <div class="page rank">
    <div class="page-head">
      <div>
        <h1 class="page-title">排行榜</h1>
        <p class="page-desc">每答一题积 1 分，榜单只展示昵称与头像</p>
      </div>
      <div class="row" style="gap: 6px">
        <button v-for="p in PERIODS" :key="p.value" class="chip"
          :class="{ 'chip--on': period === p.value }" @click="pick(p.value)">
          {{ p.label }}
        </button>
      </div>
    </div>

    <div v-if="loading" class="card" style="padding: var(--sp-4)">
      <div v-for="i in 8" :key="i" class="skeleton" style="height: 52px; margin-bottom: 8px"></div>
    </div>

    <div v-else class="card rank-list stagger">
      <EmptyState v-if="!items.length" icon="🕊️" title="榜上还没有人"
        desc="去学几个词，你就是第一个" />
      <div v-for="it in items" :key="it.rank" class="rank-row" :class="{ 'rank-row--me': it.isMe }">
        <span class="rank-no num" :class="`rank-no--${Math.min(it.rank, 4)}`">
          {{ MEDALS[it.rank] || it.rank }}
        </span>
        <span class="rank-avatar">{{ (it.nickname || '匿').slice(0, 1) }}</span>
        <span class="rank-name">{{ it.nickname || '已注销用户' }}</span>
        <span class="badge badge--cyan" v-if="it.isMe">我</span>
        <span class="grow"></span>
        <b class="rank-score num">{{ it.score }}</b>
      </div>

      <!-- 我的排名（未上榜时固定展示，文档 12.5） -->
      <div class="rank-row rank-row--me rank-me-fixed" v-if="my.rank === null">
        <span class="rank-no">—</span>
        <span class="rank-avatar">我</span>
        <span class="rank-name">我</span>
        <span class="grow"></span>
        <span class="tiny">暂未上榜{{ my.score ? ` · 当前 ${my.score} 分` : '' }}</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.rank-list {
  padding: var(--sp-2) var(--sp-5);
}
.rank-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 8px;
  border-bottom: 1px solid var(--outline);
  border-radius: 10px;
}
.rank-row:last-of-type {
  border-bottom: none;
}
.rank-row--me {
  background: var(--c-primary-soft);
}
.rank-no {
  width: 34px;
  text-align: center;
  font-weight: 700;
  font-size: 15px;
  color: var(--text-3);
  flex: none;
}
.rank-no--1, .rank-no--2, .rank-no--3 {
  font-size: 20px;
}
.rank-avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: var(--grad-primary);
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
}
.rank-name {
  font-weight: 600;
  font-size: 14px;
}
.rank-score {
  font-size: 17px;
  color: var(--c-primary-strong);
}
.rank-me-fixed {
  position: sticky;
  bottom: 0;
  background: var(--c-primary-soft);
  box-shadow: 0 -6px 18px rgba(16, 34, 43, 0.08);
}
</style>
