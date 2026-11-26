<script setup>
/** 生词本（接口 #30-#32）：关键字/来源过滤 + 移出（#32 幂等 204） */
import { onMounted, reactive, ref } from 'vue'
import { notebookList, notebookRemove } from '@/api/social'
import EmptyState from '@/components/EmptyState.vue'
import Pagination from '@/components/Pagination.vue'
import { fmtDateTime } from '@/utils/format'
import { toast } from '@/utils/toast'

const query = reactive({ page: 1, size: 10, keyword: '', source: '' })
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const keywordInput = ref('')

const SOURCES = [
  { value: '', label: '全部' },
  { value: 'MANUAL', label: '手动收藏' },
  { value: 'FORGOTTEN', label: '答错收录' },
]

async function load() {
  loading.value = true
  try {
    const vo = await notebookList(query)
    rows.value = vo.records || []
    total.value = vo.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  query.keyword = keywordInput.value.trim()
  query.page = 1
  load()
}

function pickSource(s) {
  query.source = s
  query.page = 1
  load()
}

async function remove(w) {
  await notebookRemove(w.wordId)
  toast.success(`已移出「${w.spelling}」`)
  await load()
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">生词本</h1>
        <p class="page-desc">答错的词会自动进来，也可以手动收藏</p>
      </div>
      <form class="row" @submit.prevent="search">
        <input v-model="keywordInput" class="input" style="width: 220px" placeholder="搜索单词 / 释义" />
        <button class="btn btn--tonal" type="submit">搜索</button>
      </form>
    </div>

    <div class="chips wrap mb-6">
      <button v-for="s in SOURCES" :key="s.value" class="chip"
        :class="{ 'chip--on': query.source === s.value }" @click="pickSource(s.value)">
        {{ s.label }}
      </button>
    </div>

    <div v-if="loading" class="card" style="padding: var(--sp-4)">
      <div v-for="i in 6" :key="i" class="skeleton" style="height: 56px; margin-bottom: 8px"></div>
    </div>

    <div v-else-if="!rows.length" class="card">
      <EmptyState icon="⭐" title="生词本是空的"
        desc="学习时答错的词会自动收录，也可以在这里手动收藏" />
    </div>

    <div v-else class="card nb-list stagger">
      <div v-for="w in rows" :key="w.wordId" class="nb-row">
        <div class="nb-main">
          <div class="row" style="gap: 10px">
            <span class="nb-spell">{{ w.spelling }}</span>
            <span class="tiny phon">{{ w.phoneticUk || w.phoneticUs || '' }}</span>
            <span class="badge" :class="w.source === 'MANUAL' ? 'badge--cyan' : 'badge--amber'">
              {{ w.source === 'MANUAL' ? '手动收藏' : '答错收录' }}
            </span>
          </div>
          <p class="nb-def">{{ w.definition || '—' }}</p>
        </div>
        <div class="nb-side">
          <span class="tiny">{{ fmtDateTime(w.addedAt) }}</span>
          <button class="btn btn--sm btn--danger" @click="remove(w)">移出</button>
        </div>
      </div>
      <Pagination :page="query.page" :size="query.size" :total="total"
        @change="(p) => { query.page = p; load() }" />
    </div>
  </div>
</template>

<style scoped>
.chips {
  display: flex;
  gap: 8px;
}
.nb-list {
  padding: var(--sp-2) var(--sp-5);
}
.nb-row {
  display: flex;
  align-items: center;
  gap: var(--sp-4);
  padding: 14px 4px;
  border-bottom: 1px solid var(--outline);
}
.nb-row:last-of-type {
  border-bottom: none;
}
.nb-main {
  flex: 1;
  min-width: 0;
}
.nb-spell {
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 15.5px;
}
.phon {
  color: #7aa0ad;
}
.nb-def {
  color: var(--text-2);
  font-size: 13px;
  margin-top: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.nb-side {
  display: flex;
  align-items: center;
  gap: var(--sp-4);
  flex: none;
}
@media (max-width: 640px) {
  .nb-side {
    flex-direction: column;
    align-items: flex-end;
    gap: 6px;
  }
}
</style>
