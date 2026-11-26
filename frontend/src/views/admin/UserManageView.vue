<script setup>
/** 用户管理（#40）：关键字（username/nickname）+ 角色/状态过滤，不返回密码 */
import { onMounted, reactive, ref } from 'vue'
import { userList } from '@/api/admin'
import EmptyState from '@/components/EmptyState.vue'
import Pagination from '@/components/Pagination.vue'
import { fmtDateTime } from '@/utils/format'

const query = reactive({ page: 1, size: 10, keyword: '', role: '', status: '' })
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const keywordInput = ref('')

async function load() {
  loading.value = true
  try {
    const vo = await userList(query)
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

function setFilter(key, val) {
  query[key] = val
  query.page = 1
  load()
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">用户管理</h1>
        <p class="page-desc">列表不返回密码字段（文档 9.9）；禁用/启用本期不做</p>
      </div>
      <form class="row" @submit.prevent="search">
        <input v-model="keywordInput" class="input" style="width: 220px" placeholder="用户名 / 昵称" />
        <button class="btn btn--tonal" type="submit">搜索</button>
      </form>
    </div>

    <div class="row wrap mb-4" style="gap: 8px">
      <button class="chip" :class="{ 'chip--on': !query.role && query.status === '' }" @click="setFilter('role', ''); setFilter('status', '')">全部</button>
      <button class="chip" :class="{ 'chip--on': query.role === 'ADMIN' }" @click="setFilter('role', 'ADMIN')">管理员</button>
      <button class="chip" :class="{ 'chip--on': query.role === 'USER' }" @click="setFilter('role', 'USER')">普通用户</button>
      <span style="width: 1px; height: 20px; background: var(--outline)"></span>
      <button class="chip" :class="{ 'chip--on': query.status === '1' }" @click="setFilter('status', '1')">正常</button>
      <button class="chip" :class="{ 'chip--on': query.status === '0' }" @click="setFilter('status', '0')">停用</button>
    </div>

    <div v-if="loading" class="card" style="padding: var(--sp-4)">
      <div v-for="i in 5" :key="i" class="skeleton" style="height: 44px; margin-bottom: 8px"></div>
    </div>

    <div v-else-if="!rows.length" class="card">
      <EmptyState icon="👥" title="没有匹配的用户" />
    </div>

    <div v-else class="card" style="overflow-x: auto">
      <table class="table">
        <thead>
          <tr>
            <th>ID</th><th>用户名</th><th>昵称</th><th>角色</th><th>状态</th><th>注册时间</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="u in rows" :key="u.id">
            <td class="num tiny">{{ u.id }}</td>
            <td style="font-weight: 600">{{ u.username }}</td>
            <td>{{ u.nickname || '—' }}</td>
            <td><span class="badge" :class="u.role === 'ADMIN' ? 'badge--cyan' : 'badge--gray'">{{ u.roleDesc || u.role }}</span></td>
            <td><span class="badge" :class="u.status === 1 ? 'badge--green' : 'badge--red'">{{ u.statusDesc || (u.status === 1 ? '正常' : '停用') }}</span></td>
            <td class="muted">{{ fmtDateTime(u.gmtCreate) }}</td>
          </tr>
        </tbody>
      </table>
      <Pagination :page="query.page" :size="query.size" :total="total"
        @change="(p) => { query.page = p; load() }" />
    </div>
  </div>
</template>
