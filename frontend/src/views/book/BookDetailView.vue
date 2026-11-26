<script setup>
/** 词书详情（接口 #8/#9）：游客可看单词；登录后可一键开始学习（建/换计划，#19） */
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { bookDetail, bookWords } from '@/api/book'
import { createPlan, myPlan } from '@/api/study'
import { useUserStore } from '@/stores/user'
import ConfirmModal from '@/components/ConfirmModal.vue'
import EmptyState from '@/components/EmptyState.vue'
import Pagination from '@/components/Pagination.vue'
import { toast } from '@/utils/toast'
import { CATEGORY_LABEL } from '@/utils/validate'

const route = useRoute()
const router = useRouter()
const user = useUserStore()

const bookId = Number(route.params.id)
const book = ref(null)
const words = ref([])
const wordTotal = ref(0)
const wordQuery = reactive({ page: 1, size: 20 })
const loading = ref(true)
const switching = ref(false)
const showSwitch = ref(false)

async function loadBook() {
  book.value = await bookDetail(bookId)
}

async function loadWords() {
  const vo = await bookWords(bookId, wordQuery)
  words.value = vo.records || []
  wordTotal.value = vo.total || 0
}

async function startStudy() {
  if (!user.isLogin) {
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  const plan = await myPlan().catch(() => null)
  if (plan && Number(plan.bookId) !== bookId) {
    showSwitch.value = true
    return
  }
  if (!plan) await doCreate()
  else router.push('/study/new')
}

async function doCreate() {
  switching.value = true
  try {
    await createPlan({ bookId, dailyNewLimit: 20, dailyReviewLimit: 50 })
    toast.success('学习计划已创建')
    router.push('/study/new')
  } finally {
    switching.value = false
  }
}

onMounted(async () => {
  try {
    await loadBook()
    await loadWords()
  } catch {
    book.value = null
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page">
    <div v-if="loading" class="skeleton" style="height: 140px"></div>
    <EmptyState v-else-if="!book" icon="🕵️" title="词书不存在或已删除" />
    <template v-else>
      <section class="hero card card--tint">
        <div>
          <div class="row wrap" style="gap: 10px">
            <span class="badge badge--cyan">{{ CATEGORY_LABEL[book.category] || book.category }}</span>
            <span v-if="!book.isPublic" class="badge badge--gray">未公开</span>
          </div>
          <h1 class="hero__name">{{ book.name }}</h1>
          <p class="hero__desc">{{ book.description || '暂无简介' }}</p>
          <div class="hero__meta">
            <span><b class="num">{{ book.wordCount }}</b> 个单词</span>
            <span>创建人 {{ book.createdByName || '官方' }}</span>
          </div>
        </div>
        <button class="btn btn--primary btn--lg" @click="startStudy">
          {{ user.isLogin ? '开始学习' : '登录后学习' }}
        </button>
      </section>

      <section class="card mt-6" style="padding: var(--sp-5)">
        <div class="row row--between mb-4">
          <h2 class="sec-title">词表</h2>
          <span class="tiny">按加入顺序排列 · 共 {{ wordTotal }} 词</span>
        </div>

        <div v-if="wordQuery.page === 1 && !words.length && !wordTotal">
          <EmptyState icon="📄" title="该词书还没有单词" />
        </div>

        <table v-else class="table word-table">
          <thead>
            <tr>
              <th style="width: 52px">#</th>
              <th>单词</th>
              <th>音标</th>
              <th>释义</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(w, i) in words" :key="w.id">
              <td class="num tiny">{{ (wordQuery.page - 1) * wordQuery.size + i + 1 }}</td>
              <td class="word-spell">{{ w.spelling }}</td>
              <td class="tiny phon">{{ w.phoneticUk || w.phoneticUs || '—' }}</td>
              <td class="muted">{{ w.definition || '—' }}</td>
            </tr>
          </tbody>
        </table>

        <Pagination :page="wordQuery.page" :size="wordQuery.size" :total="wordTotal"
          @change="(p) => { wordQuery.page = p; loadWords() }" />
      </section>
    </template>

    <ConfirmModal
      :open="showSwitch"
      title="切换学习词书？"
      :text="`当前已有进行中的计划。\n换到《${book?.name}》会自动结束旧计划，已学进度不会丢失。`"
      confirm-text="切换并开始"
      :loading="switching"
      @close="showSwitch = false"
      @confirm="doCreate"
    />
  </div>
</template>

<style scoped>
.hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-6);
  padding: var(--sp-8);
  flex-wrap: wrap;
}
.hero__name {
  font-family: var(--font-display);
  font-size: 26px;
  letter-spacing: -0.01em;
  margin: 10px 0 8px;
}
.hero__desc {
  color: var(--text-2);
  font-size: 13.5px;
  line-height: 1.7;
  max-width: 560px;
}
.hero__meta {
  display: flex;
  gap: var(--sp-5);
  margin-top: var(--sp-4);
  color: var(--text-2);
  font-size: 13px;
}
.hero__meta b {
  color: var(--c-primary-strong);
  font-size: 16px;
}
.sec-title {
  font-size: 16px;
  font-weight: 700;
}
.word-table {
  margin-top: var(--sp-2);
}
.word-spell {
  font-family: var(--font-display);
  font-weight: 600;
  font-size: 14.5px;
}
.phon {
  color: #7aa0ad;
  white-space: nowrap;
}
</style>
