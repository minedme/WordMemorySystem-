<script setup>
/** 系统概览（#43）+ 缓存清理（#44）：一条 UNION ALL 的五个数字；白名单外后端 400 */
import { onMounted, ref } from 'vue'
import { evictCache, systemStats } from '@/api/admin'
import ConfirmModal from '@/components/ConfirmModal.vue'
import { toast } from '@/utils/toast'

const CACHE_KEYS = [
  { key: 'wordbook', label: '词书缓存', desc: 'cache:wordbook:* · 详情 30 分钟 TTL' },
  { key: 'word', label: '单词缓存', desc: '单词检索结果' },
  { key: 'stats', label: '统计缓存', desc: 'stats:overview:* / stats:system' },
  { key: 'rank', label: '排行榜', desc: 'rank:week / month / all' },
]

const stats = ref(null)
const loading = ref(true)
const showEvict = ref(false)
const evicting = ref(false)
const target = ref(null)

async function load() {
  loading.value = true
  try {
    stats.value = await systemStats()
  } finally {
    loading.value = false
  }
}

function askEvict(item) {
  target.value = item
  showEvict.value = true
}

async function doEvict() {
  evicting.value = true
  try {
    await evictCache(target.value.key)
    toast.success(`已清理「${target.value.label}」`)
    showEvict.value = false
    await load()
  } catch {
    // 白名单校验 400 已由拦截器提示
  } finally {
    evicting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page stagger">
    <div class="page-head">
      <div>
        <h1 class="page-title">系统概览</h1>
        <p class="page-desc">五个数字来自同一条 UNION ALL，同一时刻快照（缓存 5 分钟）</p>
      </div>
    </div>

    <div v-if="loading" class="stat5">
      <div class="skeleton" style="height: 108px"></div>
      <div class="skeleton" style="height: 108px"></div>
      <div class="skeleton" style="height: 108px"></div>
      <div class="skeleton" style="height: 108px"></div>
      <div class="skeleton" style="height: 108px"></div>
    </div>
    <div v-else-if="stats" class="stat5">
      <div class="card sys"><b class="num">{{ stats.userCount }}</b><span>注册用户</span></div>
      <div class="card sys sys--grad"><b class="num">{{ stats.wordCount }}</b><span>词库单词</span></div>
      <div class="card sys"><b class="num">{{ stats.bookCount }}</b><span>词书</span></div>
      <div class="card sys"><b class="num">{{ stats.recordCount }}</b><span>学习记录</span></div>
      <div class="card sys"><b class="num">{{ stats.activeToday }}</b><span>今日活跃</span></div>
    </div>

    <div class="card cache mt-6">
      <h3 class="sec">缓存清理</h3>
      <p class="tiny mt-2 mb-4">
        只能清理白名单键（#44）；令牌黑名单与会话缓存被保护，清了会导致全员掉线 / 做题丢失。
        每次清理都会写入操作日志（CACHE_EVICT）。
      </p>
      <div class="cache__grid">
        <button v-for="c in CACHE_KEYS" :key="c.key" class="cache__item" @click="askEvict(c)">
          <b>{{ c.label }}</b>
          <span class="tiny">{{ c.desc }}</span>
          <span class="cache__go">清理 →</span>
        </button>
      </div>
    </div>

    <ConfirmModal :open="showEvict" :title="`清理「${target?.label}」？`"
      :text="`将删除 ${target?.key} 相关的全部缓存键。\n清掉后首个请求会回源查库，短暂变慢，属正常现象。`"
      confirm-text="确认清理" danger :loading="evicting" @close="showEvict = false" @confirm="doEvict" />
  </div>
</template>

<style scoped>
.stat5 {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: var(--sp-4);
}
.sys {
  padding: var(--sp-5);
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.sys b {
  font-size: 30px;
  line-height: 1;
  color: var(--text-1);
}
.sys span {
  font-size: 12.5px;
  color: var(--text-3);
}
.sys--grad {
  background: var(--grad-btn);
}
.sys--grad b,
.sys--grad span {
  color: #fff;
}
.cache {
  padding: var(--sp-6);
}
.sec {
  font-size: 15px;
  font-weight: 700;
}
.cache__grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--sp-3);
}
.cache__item {
  text-align: left;
  padding: var(--sp-4);
  border-radius: var(--r-md);
  border: 1.5px solid var(--outline);
  display: flex;
  flex-direction: column;
  gap: 6px;
  transition: all var(--dur-fast) ease;
}
.cache__item:hover {
  border-color: var(--c-danger);
  background: #fdf7f7;
}
.cache__item b {
  font-size: 14px;
}
.cache__go {
  font-size: 12.5px;
  color: var(--c-danger);
  font-weight: 600;
}
@media (max-width: 960px) {
  .stat5,
  .cache__grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
