<script setup>
/** 管理后台布局：左侧功能导航 + 顶栏（文档 12.1 AdminLayout） */
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const user = useUserStore()

const nav = [
  { path: '/admin/overview', label: '系统概览', icon: '📈' },
  { path: '/admin/books', label: '词书管理', icon: '📚' },
  { path: '/admin/import', label: '单词导入', icon: '📥' },
  { path: '/admin/users', label: '用户管理', icon: '👥' },
  { path: '/admin/logs', label: '操作日志', icon: '📝' },
]

function isActive(path) {
  return router.currentRoute.value.path.startsWith(path)
}
</script>

<template>
  <div class="ashell">
    <aside class="aside">
      <div class="aside__brand">
        <span class="aside__mark">管</span>
        <div>
          <div class="aside__title">管理后台</div>
          <div class="tiny">{{ user.nickname }}</div>
        </div>
      </div>
      <nav class="aside__nav">
        <router-link
          v-for="n in nav"
          :key="n.path"
          :to="n.path"
          class="aside__item"
          :class="{ 'aside__item--on': isActive(n.path) }"
        >
          <span>{{ n.icon }}</span>{{ n.label }}
        </router-link>
      </nav>
      <div class="aside__foot">
        <router-link to="/today" class="btn btn--outlined btn--sm" style="width: 100%">
          ← 返回应用
        </router-link>
      </div>
    </aside>
    <main class="amain">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.ashell {
  display: flex;
  min-height: 100vh;
  background: var(--bg);
}
.aside {
  width: var(--sidebar-w);
  flex: none;
  background: var(--surface);
  border-right: 1px solid var(--outline);
  padding: var(--sp-5) var(--sp-3);
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 0;
  height: 100vh;
}
.aside__brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 var(--sp-2) var(--sp-5);
}
.aside__mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--grad-primary);
  color: #fff;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}
.aside__title {
  font-family: var(--font-display);
  font-weight: 700;
}
.aside__nav {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
}
.aside__item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 10px;
  color: var(--text-2);
  font-size: 14px;
  font-weight: 500;
  transition: all var(--dur-fast) ease;
}
.aside__item:hover {
  background: var(--surface-2);
  color: var(--text-1);
}
.aside__item--on {
  background: var(--grad-btn);
  color: #fff;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(8, 145, 178, 0.25);
}
.aside__foot {
  padding-top: var(--sp-3);
  border-top: 1px solid var(--outline);
}
.amain {
  flex: 1;
  min-width: 0;
  overflow-x: auto;
}
@media (max-width: 700px) {
  .ashell {
    flex-direction: column;
  }
  .aside {
    position: static;
    height: auto;
    width: 100%;
    flex-direction: row;
    align-items: center;
    gap: var(--sp-3);
    overflow-x: auto;
  }
  .aside__nav {
    flex-direction: row;
  }
  .aside__foot {
    border: none;
    padding: 0;
  }
}
</style>
