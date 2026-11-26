<script setup>
/**
 * 词书管理（#10-#14 + #9/#17）：CRUD、逻辑删除、加词（单词检索勾选）、词内单词移除
 */
import { onMounted, reactive, ref } from 'vue'
import {
  addWords, bookWords, createBook, deleteBook, listBooks, removeWord, searchWords, updateBook,
} from '@/api/book'
import ConfirmModal from '@/components/ConfirmModal.vue'
import EmptyState from '@/components/EmptyState.vue'
import Pagination from '@/components/Pagination.vue'
import { toast } from '@/utils/toast'
import { BOOK_CATEGORIES, CATEGORY_LABEL, checkBookName } from '@/utils/validate'

const rows = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10 })
const loading = ref(true)

// 新建/编辑
const editing = ref(null) // null | {} 新建 | {...} 编辑
const saving = ref(false)
const formErr = reactive({ name: '' })

// 删除
const showDelete = ref(false)
const delTarget = ref(null)
const deleting = ref(false)

// 词管理抽屉
const drawerBook = ref(null)
const words = ref([])
const wordTotal = ref(0)
const wordQuery = reactive({ page: 1, size: 10 })
const wordLoading = ref(false)
// 加词搜索
const searchKeyword = ref('')
const searchResults = ref([])
const searching = ref(false)
const selected = reactive({})
const adding = ref(false)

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

function openCreate() {
  editing.value = { id: null, name: '', category: 'CET4', description: '', cover: '', isPublic: true }
  formErr.name = ''
}

function openEdit(b) {
  editing.value = { ...b }
  formErr.name = ''
}

async function save() {
  const f = editing.value
  formErr.name = checkBookName(f.name) || ''
  if (formErr.name) return
  saving.value = true
  try {
    const payload = {
      name: f.name,
      category: f.category,
      description: f.description || '',
      cover: f.cover || '',
      isPublic: !!f.isPublic,
    }
    if (f.id) {
      await updateBook(f.id, payload)
      toast.success('词书已更新')
    } else {
      await createBook(payload)
      toast.success('词书已创建')
    }
    editing.value = null
    await load()
  } finally {
    saving.value = false
  }
}

function askDelete(b) {
  delTarget.value = b
  showDelete.value = true
}

async function doDelete() {
  deleting.value = true
  try {
    await deleteBook(delTarget.value.id)
    toast.success('词书已删除（逻辑删除）')
    showDelete.value = false
    await load()
  } finally {
    deleting.value = false
  }
}

/* ---------- 词管理 ---------- */
async function openDrawer(b) {
  drawerBook.value = b
  wordQuery.page = 1
  searchResults.value = []
  searchKeyword.value = ''
  Object.keys(selected).forEach((k) => delete selected[k])
  await loadWords()
}

async function loadWords() {
  wordLoading.value = true
  try {
    const vo = await bookWords(drawerBook.value.id, wordQuery)
    words.value = vo.records || []
    wordTotal.value = vo.total || 0
  } finally {
    wordLoading.value = false
  }
}

async function doSearch() {
  const kw = searchKeyword.value.trim()
  if (!kw) return
  searching.value = true
  try {
    const vo = await searchWords({ page: 1, size: 20, keyword: kw })
    searchResults.value = vo.records || []
  } finally {
    searching.value = false
  }
}

function toggleSelect(w) {
  if (selected[w.id]) delete selected[w.id]
  else selected[w.id] = true
}

async function doAddWords() {
  const ids = Object.keys(selected).map(Number)
  if (!ids.length) return
  adding.value = true
  try {
    const res = await addWords(drawerBook.value.id, ids)
    toast.success(`新增 ${res.added} 个，跳过已关联 ${res.skipped} 个`)
    searchResults.value = []
    searchKeyword.value = ''
    Object.keys(selected).forEach((k) => delete selected[k])
    drawerBook.value.wordCount = res.wordCount
    await Promise.all([loadWords(), load()])
  } finally {
    adding.value = false
  }
}

async function doRemoveWord(w) {
  await removeWord(drawerBook.value.id, w.id)
  toast.success(`已移除「${w.spelling}」`)
  await Promise.all([loadWords(), load()])
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">词书管理</h1>
        <p class="page-desc">删除为逻辑删除；关联变更会同步重算 word_count</p>
      </div>
      <button class="btn btn--primary" @click="openCreate">＋ 新建词书</button>
    </div>

    <div v-if="loading" class="card" style="padding: var(--sp-4)">
      <div v-for="i in 5" :key="i" class="skeleton" style="height: 44px; margin-bottom: 8px"></div>
    </div>

    <div v-else-if="!rows.length" class="card">
      <EmptyState icon="📚" title="还没有词书" />
    </div>

    <div v-else class="card" style="overflow-x: auto">
      <table class="table">
        <thead>
          <tr>
            <th>ID</th><th>名称</th><th>分类</th><th>单词数</th><th>可见性</th><th>创建人</th><th style="width: 220px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="b in rows" :key="b.id">
            <td class="num tiny">{{ b.id }}</td>
            <td style="font-weight: 600">{{ b.name }}</td>
            <td><span class="badge badge--cyan">{{ CATEGORY_LABEL[b.category] || b.category }}</span></td>
            <td class="num">{{ b.wordCount }}</td>
            <td>
              <span class="badge" :class="b.isPublic ? 'badge--green' : 'badge--gray'">
                {{ b.isPublic ? '公开' : '未公开' }}
              </span>
            </td>
            <td class="muted">{{ b.createdByName || '—' }}</td>
            <td>
              <div class="row" style="gap: 4px">
                <button class="btn btn--sm btn--tonal" @click="openDrawer(b)">词管理</button>
                <button class="btn btn--sm btn--outlined" @click="openEdit(b)">编辑</button>
                <button class="btn btn--sm btn--danger" @click="askDelete(b)">删除</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
      <Pagination :page="query.page" :size="query.size" :total="total"
        @change="(p) => { query.page = p; load() }" />
    </div>

    <!-- 新建 / 编辑 -->
    <Teleport to="body">
      <div v-if="editing" class="modal-mask" @click.self="editing = null">
        <div class="modal">
          <div class="modal-head">
            <div class="modal-title">{{ editing.id ? '编辑词书' : '新建词书' }}</div>
            <button class="modal-x" @click="editing = null">✕</button>
          </div>
          <div class="field mb-4">
            <label class="field-label">名称（≤64 字）</label>
            <input v-model.trim="editing.name" class="input" :class="{ 'input--error': formErr.name }" />
            <span v-if="formErr.name" class="field-err">{{ formErr.name }}</span>
          </div>
          <div class="row" style="gap: var(--sp-4)">
            <div class="field grow">
              <label class="field-label">分类</label>
              <select v-model="editing.category" class="select">
                <option v-for="c in BOOK_CATEGORIES" :key="c" :value="c">{{ CATEGORY_LABEL[c] }}</option>
              </select>
            </div>
            <div class="field" style="justify-content: flex-end">
              <label class="field-label">是否公开</label>
              <button class="chip" :class="{ 'chip--on': editing.isPublic }"
                @click="editing.isPublic = !editing.isPublic">
                {{ editing.isPublic ? '公开' : '未公开' }}
              </button>
            </div>
          </div>
          <div class="field mb-4">
            <label class="field-label">简介（≤500 字）</label>
            <textarea v-model="editing.description" class="input" rows="3"></textarea>
          </div>
          <div class="field">
            <label class="field-label">封面地址（可选）</label>
            <input v-model.trim="editing.cover" class="input" placeholder="https://..." />
          </div>
          <div class="modal-foot">
            <button class="btn btn--outlined" @click="editing = null">取消</button>
            <button class="btn btn--primary" :disabled="saving" @click="save">
              {{ saving ? '保存中…' : '保存' }}
            </button>
          </div>
        </div>
      </div>
    </Teleport>

    <!-- 词管理抽屉 -->
    <Teleport to="body">
      <div v-if="drawerBook" class="modal-mask" @click.self="drawerBook = null">
        <div class="modal" style="width: min(760px, 100%)">
          <div class="modal-head">
            <div class="modal-title">词管理 · {{ drawerBook.name }}（{{ drawerBook.wordCount }} 词）</div>
            <button class="modal-x" @click="drawerBook = null">✕</button>
          </div>

          <!-- 加词 -->
          <div class="row" style="gap: 8px">
            <input v-model="searchKeyword" class="input grow" placeholder="按拼写 / 释义搜索单词，勾选后加入词书"
              @keyup.enter="doSearch" />
            <button class="btn btn--tonal" :disabled="searching" @click="doSearch">
              {{ searching ? '搜索中…' : '搜索' }}
            </button>
            <button class="btn btn--primary" :disabled="!Object.keys(selected).length || adding" @click="doAddWords">
              加入所选（{{ Object.keys(selected).length }}）
            </button>
          </div>
          <div v-if="searchResults.length" class="search-box">
            <label v-for="w in searchResults" :key="w.id" class="search-row"
              :class="{ 'search-row--on': selected[w.id] }">
              <input type="checkbox" :checked="!!selected[w.id]" @change="toggleSelect(w)" />
              <b class="search-spell">{{ w.spelling }}</b>
              <span class="tiny">{{ w.definition }}</span>
            </label>
          </div>

          <!-- 词表 -->
          <div class="mt-6" style="max-height: 320px; overflow-y: auto">
            <div v-if="wordLoading" class="skeleton" style="height: 40px"></div>
            <EmptyState v-else-if="!words.length" icon="📄" title="词书里还没有单词" />
            <table v-else class="table">
              <thead>
                <tr><th>单词</th><th>音标</th><th>释义</th><th style="width: 80px"></th></tr>
              </thead>
              <tbody>
                <tr v-for="w in words" :key="w.id">
                  <td style="font-weight: 600; font-family: var(--font-display)">{{ w.spelling }}</td>
                  <td class="tiny">{{ w.phoneticUk || w.phoneticUs || '—' }}</td>
                  <td class="muted">{{ w.definition || '—' }}</td>
                  <td><button class="btn btn--sm btn--danger" @click="doRemoveWord(w)">移除</button></td>
                </tr>
              </tbody>
            </table>
            <Pagination :page="wordQuery.page" :size="wordQuery.size" :total="wordTotal"
              @change="(p) => { wordQuery.page = p; loadWords() }" />
          </div>
        </div>
      </div>
    </Teleport>

    <ConfirmModal :open="showDelete" title="删除词书？"
      :text="`《${delTarget?.name}》将被逻辑删除。\n词书内关联关系会物理清空，用户已产生的学习进度保留。`"
      confirm-text="删除" danger :loading="deleting" @close="showDelete = false" @confirm="doDelete" />
  </div>
</template>

<style scoped>
.modal-x {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  color: var(--text-3);
}
.modal-x:hover {
  background: var(--surface-2);
}
.search-box {
  margin-top: var(--sp-3);
  max-height: 180px;
  overflow-y: auto;
  border: 1px solid var(--outline);
  border-radius: var(--r-md);
}
.search-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border-bottom: 1px solid var(--outline);
  cursor: pointer;
  font-size: 13px;
}
.search-row:last-child {
  border-bottom: none;
}
.search-row:hover {
  background: var(--surface-2);
}
.search-row--on {
  background: var(--c-primary-soft);
}
.search-spell {
  font-family: var(--font-display);
}
</style>
