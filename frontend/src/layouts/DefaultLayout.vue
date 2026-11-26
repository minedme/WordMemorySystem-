<script setup>
/**
 * 顶部导航 + 左侧边栏（文档 12.1：DefaultLayout 顶栏+侧边）。
 * 移动端侧栏收起为底部标签栏。
 */
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const user = useUserStore()

const nav = [
  { path: '/today', label: '今日学习', icon: '📚' },
  { path: '/books', label: '词书', icon: '🗂️' },
  { path: '/review', label: '复习队列', icon: '⏰' },
  { path: '/quiz', label: '测验', icon: '🎯' },
  { path: '/notebook', label: '生词本', icon: '⭐' },
  { path: '/stats', label: '统计', icon: '📊' },
  { path: '/rank', label: '排行榜', icon: '🏆' },
]

const adminNav = { path: '/admin/overview', label: '管理后台', icon: '🛠️' }

function isActive(path) {
  return router.currentRoute.value.path.startsWith(path)
}

async function onLogout() {
  await user.logout()
  router.push({ name: 'login' })
}
</script>

<template>
  <div class="shell">
    <aside class="side">
      <div class="side__logo" @click="router.push('/today')">
        <span class="side__logo-mark">词</span>
        <span class="side__logo-text">单词记忆</span>
      </div>
      <nav class="side__nav">
        <router-link
          v-for="n in nav"
          :key="n.path"
          :to="n.path"
          class="side__item"
          :class="{ 'side__item--on': isActive(n.path) }"
        >
          <span class="side__icon">{{ n.icon }}</span>{{ n.label }}
        </router-link>
        <router-link
          v-if="user.isAdmin"
          :to="adminNav.path"
          class="side__item side__item--admin"
          :class="{ 'side__item--on': isActive(adminNav.path) }"
        >
          <span class="side__icon">{{ adminNav.icon }}</span>{{ adminNav.label }}
        </router-link>
      </nav>
      <div class="side__foot">
        <template v-if="user.isLogin">
          <router-link to="/profile" class="side__user" :class="{ 'side__item--on': isActive('/profile') }">
            <span class="side__avatar">{{ user.nickname.slice(0, 1) }}</span>
            <span class="side__name">{{ user.nickname }}</span>
          </router-link>
          <button class="side__logout" title="登出" @click="onLogout">⎋</button>
        </template>
        <router-link v-else to="/login" class="btn btn--primary" style="width: 100%">登录</router-link>
      </div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div class="topbar__logo" @click="router.push('/today')">单词记忆</div>
        <div class="topbar__spacer"></div>
        <template v-if="user.isLogin">
          <router-link to="/profile" class="topbar__user">
            <span class="side__avatar">{{ user.nickname.slice(0, 1) }}</span>
            <span>{{ user.nickname }}</span>
          </router-link>
        </template>
        <router-link v-else to="/login" class="btn btn--primary btn--sm">登录</router-link>
      </header>

      <main class="content">
        <router-view />
      </main>

      <!-- 移动端底部标签栏 -->
      <nav class="tabbar">
        <router-link v-for="n in nav.slice(0, 5)" :key="n.path" :to="n.path" class="tabbar__item"
          :class="{ 'tabbar__item--on': isActive(n.path) }">
          <span>{{ n.icon }}</span>
          <span>{{ n.label }}</span>
        </router-link>
      </nav>
    </div>
  </div>
</template>

<style scoped>
.shell {
  display: flex;
  min-height: 100vh;
}
.side {
  width: var(--sidebar-w);
  background: var(--surface);
  border-right: 1px solid var(--outline);
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 0;
  height: 100vh;
  padding: var(--sp-4) var(--sp-3);
  flex: none;
}
.side__logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: var(--sp-3) var(--sp-2) var(--sp-5);
  cursor: pointer;
}
.side__logo-mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--grad-primary);
  color: #fff;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(8, 145, 178, 0.3);
}
.side__logo-text {
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 16px;
  letter-spacing: -0.01em;
}
.side__nav {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
}
.side__item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 500;
  color: var(--text-2);
  transition: all var(--dur-fast) ease;
}
.side__item:hover {
  background: var(--surface-2);
  color: var(--text-1);
}
.side__item--on {
  background: var(--grad-btn);
  color: #fff;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(8, 145, 178, 0.25);
}
.side__item--admin {
  margin-top: var(--sp-2);
  border-top: 1px dashed var(--outline);
  padding-top: 14px;
  border-radius: 0 0 10px 10px;
}
.side__item--admin.side__item--on {
  border-top-color: transparent;
  padding-top: 10px;
  margin-top: var(--sp-2);
}
.side__icon {
  font-size: 15px;
}
.side__foot {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-top: var(--sp-3);
  border-top: 1px solid var(--outline);
}
.side__user {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: 1;
  padding: 8px 10px;
  border-radius: 10px;
}
.side__user:hover {
  background: var(--surface-2);
}
.side__avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: var(--grad-primary);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
}
.side__name {
  font-size: 13.5px;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.side__logout {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  color: var(--text-3);
  font-size: 15px;
}
.side__logout:hover {
  background: #fdecec;
  color: var(--c-danger);
}

.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.topbar {
  height: var(--topbar-h);
  display: flex;
  align-items: center;
  gap: var(--sp-4);
  padding: 0 var(--sp-6);
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid var(--outline);
  position: sticky;
  top: 0;
  z-index: 20;
}
.topbar__logo {
  display: none;
  font-family: var(--font-display);
  font-weight: 700;
  cursor: pointer;
}
.topbar__spacer {
  flex: 1;
}
.topbar__user {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13.5px;
  font-weight: 600;
  padding: 6px 12px 6px 6px;
  border-radius: var(--r-full);
}
.topbar__user:hover {
  background: var(--surface-2);
}
.content {
  flex: 1;
  background: var(--grad-soft);
}

.tabbar {
  display: none;
}

@media (max-width: 860px) {
  .side {
    display: none;
  }
  .topbar__logo {
    display: block;
  }
  .tabbar {
    display: flex;
    position: sticky;
    bottom: 0;
    background: rgba(255, 255, 255, 0.94);
    backdrop-filter: blur(8px);
    border-top: 1px solid var(--outline);
    z-index: 20;
  }
  .tabbar__item {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 2px;
    padding: 8px 0 10px;
    font-size: 10.5px;
    color: var(--text-3);
  }
  .tabbar__item--on {
    color: var(--c-primary-strong);
    font-weight: 700;
  }
}
</style>
