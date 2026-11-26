<script setup>
/** 操作日志（#42）：action 精确 + 操作人 + 时间范围（左闭右开），只增不改无删除入口 */
import { onMounted, reactive, ref } from 'vue'
import { logList } from '@/api/admin'
import EmptyState from '@/components/EmptyState.vue'
import Pagination from '@/components/Pagination.vue'
import { fmtDateTime } from '@/utils/format'

const ACTIONS = ['', 'LOGIN', 'BOOK_CREATE', 'CACHE_EVICT']

const query = reactive({
  page: 1,
  size: 10,
  action: '',
  userId: '',
  beginTime: '',
  endTime: '',
})
const rows = ref([])
const total = ref(0)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const vo = await logList(query)
    rows.value = vo.records || []
    total.value = vo.total || 0
  } finally {
    loading.value = false
  }
}

function resetAndLoad() {
  query.page = 1
  load()
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">操作日志</h1>
        <p class="page-desc">只增不改（含管理员），时间区间为左闭右开 [begin, end)</p>
      </div>
    </div>

    <div class="card filters mb-4">
      <div class="field">
        <label class="field-label">动作</label>
        <select v-model="query.action" class="select" @change="resetAndLoad">
          <option v-for="a in ACTIONS" :key="a" :value="a">{{ a || '全部' }}</option>
        </select>
      </div>
      <div class="field">
        <label class="field-label">操作人 ID</label>
        <input v-model="query.userId" class="input" type="number" placeholder="如 1001"
          @change="resetAndLoad" />
      </div>
      <div class="field">
        <label class="field-label">开始时间（含）</label>
        <input v-model="query.beginTime" class="input" type="datetime-local" @change="resetAndLoad" />
      </div>
      <div class="field">
        <label class="field-label">结束时间（不含）</label>
        <input v-model="query.endTime" class="input" type="datetime-local" @change="resetAndLoad" />
      </div>
    </div>

    <div v-if="loading" class="card" style="padding: var(--sp-4)">
      <div v-for="i in 5" :key="i" class="skeleton" style="height: 44px; margin-bottom: 8px"></div>
    </div>

    <div v-else-if="!rows.length" class="card">
      <EmptyState icon="📝" title="没有匹配的日志" />
    </div>

    <div v-else class="card" style="overflow-x: auto">
      <table class="table">
        <thead>
          <tr>
            <th>时间</th><th>操作人</th><th>动作</th><th>目标</th><th>IP</th><th style="min-width: 260px">摘要</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="l in rows" :key="l.id">
            <td class="tiny" style="white-space: nowrap">{{ fmtDateTime(l.gmtCreate) }}</td>
            <td>{{ l.nickname || (l.userId ? `#${l.userId}` : '匿名') }}</td>
            <td><span class="badge badge--cyan">{{ l.action }}</span></td>
            <td class="muted">{{ l.target }}</td>
            <td class="tiny">{{ l.ip || '—' }}</td>
            <td class="log-detail">{{ l.detail }}</td>
          </tr>
        </tbody>
      </table>
      <Pagination :page="query.page" :size="query.size" :total="total"
        @change="(p) => { query.page = p; load() }" />
    </div>
  </div>
</template>

<style scoped>
.filters {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--sp-4);
  padding: var(--sp-5);
}
.log-detail {
  font-size: 12.5px;
  color: var(--text-2);
  word-break: break-all;
}
@media (max-width: 960px) {
  .filters {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
