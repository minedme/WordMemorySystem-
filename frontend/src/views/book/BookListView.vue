<script setup>
/** 词书广场（接口 #7）：游客可浏览，分类筛选 + 关键字 + 分页 */
import { onMounted, reactive, ref } from 'vue'
import { listBooks } from '@/api/book'
import EmptyState from '@/components/EmptyState.vue'
import Pagination from '@/components/Pagination.vue'
import { CATEGORY_LABEL, BOOK_CATEGORIES } from '@/utils/validate'

const query = reactive({ page: 1, size: 12, category: '', keyword: '' })
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const keywordInput = ref('')

async function load() {
  loading.value = true
  try {
    const vo = await listBooks(query)
    rows.value = vo.records || []
    total.value = vo.total || 0
  } finally {
    loading.value = false
  }
}

function pickCategory(c) {
  query.category = query.category === c ? '' : c
  query.page = 1
  load()
}

function search() {
  query.keyword = keywordInput.value.trim()
  query.page = 1
  load()
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">词书广场</h1>
        <p class="page-desc">选一本词书，开始有节奏的记忆</p>
      </div>
      <form class="row" @submit.prevent="search">
        <input v-model="keywordInput" class="input" style="width: 220px" placeholder="搜索词书名称 / 简介" />
        <button class="btn btn--tonal" type="submit">搜索</button>
      </form>
    </div>

    <div class="chips wrap mb-6">
      <button class="chip" :class="{ 'chip--on': !query.category }" @click="pickCategory('')">全部</button>
      <button
        v-for="c in BOOK_CATEGORIES"
        :key="c"
        class="chip"
        :class="{ 'chip--on': query.category === c }"
        @click="pickCategory(c)"
      >
        {{ CATEGORY_LABEL[c] }}
      </button>
    </div>

    <div v-if="loading" class="grid">
      <div v-for="i in 8" :key="i" class="skeleton book-card" style="height: 148px"></div>
    </div>

    <EmptyState v-else-if="!rows.length" icon="🗃️" title="没有找到词书"
      desc="换个关键字或分类试试" />

    <div v-else class="grid stagger">
      <router-link v-for="b in rows" :key="b.id" :to="`/books/${b.id}`" class="book-card card card--hover">
        <div class="book-card__top">
          <span class="badge badge--cyan">{{ CATEGORY_LABEL[b.category] || b.category }}</span>
          <span v-if="!b.isPublic" class="badge badge--gray">未公开</span>
        </div>
        <h3 class="book-card__name">{{ b.name }}</h3>
        <p class="book-card__desc">{{ b.description || '暂无简介' }}</p>
        <div class="book-card__foot">
          <span class="num strong">{{ b.wordCount }}</span>
          <span class="tiny">个单词</span>
          <span class="grow"></span>
          <span class="tiny">{{ b.createdByName || '官方' }}</span>
        </div>
      </router-link>
    </div>

    <Pagination :page="query.page" :size="query.size" :total="total"
      @change="(p) => { query.page = p; load() }" />
  </div>
</template>

<style scoped>
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: var(--sp-4);
}
.book-card {
  padding: var(--sp-5);
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 148px;
}
.book-card__top {
  display: flex;
  justify-content: space-between;
}
.book-card__name {
  font-size: 16px;
  font-weight: 700;
}
.book-card__desc {
  font-size: 12.5px;
  color: var(--text-2);
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  flex: 1;
}
.book-card__foot {
  display: flex;
  align-items: baseline;
  gap: 6px;
  border-top: 1px dashed var(--outline);
  padding-top: 10px;
}
.strong {
  font-weight: 700;
  font-size: 16px;
  color: var(--c-primary-strong);
}
.chips {
  display: flex;
  gap: 8px;
}
</style>
