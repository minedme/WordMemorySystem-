<script setup>
/** 登录（接口 #2） */
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { checkPassword, checkUsername } from '@/utils/validate'

const router = useRouter()
const route = useRoute()
const user = useUserStore()

const form = reactive({ username: '', password: '' })
const errors = reactive({ username: '', password: '' })
const loading = ref(false)

function validate() {
  errors.username = checkUsername(form.username) || ''
  errors.password = checkPassword(form.password) || ''
  return !errors.username && !errors.password
}

async function submit() {
  if (!validate()) return
  loading.value = true
  try {
    await user.login(form)
    router.replace(route.query.redirect || '/today')
  } catch {
    // 错误文案已由拦截器统一提示（含 429 锁定文案）
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth">
    <div class="auth__panel">
      <div class="auth__brand">
        <div class="auth__mark">词</div>
        <h1 class="auth__slogan">记住每个单词<br />都有节奏</h1>
        <p class="auth__sub">基于 SM-2 间隔重复算法，科学安排每一次复习。</p>
        <div class="auth__dots"><i></i><i></i><i></i></div>
      </div>
    </div>

    <div class="auth__form-wrap">
      <form class="auth__form" @submit.prevent="submit">
        <h2 class="auth__title">欢迎回来</h2>
        <p class="auth__hint">登录后继续你的学习计划</p>

        <div class="field">
          <label class="field-label">用户名</label>
          <input
            v-model.trim="form.username"
            class="input"
            :class="{ 'input--error': errors.username }"
            placeholder="4-20 位字母、数字或下划线"
            autocomplete="username"
          />
          <span v-if="errors.username" class="field-err">{{ errors.username }}</span>
        </div>

        <div class="field">
          <label class="field-label">密码</label>
          <input
            v-model="form.password"
            type="password"
            class="input"
            :class="{ 'input--error': errors.password }"
            placeholder="6-32 位，含字母与数字"
            autocomplete="current-password"
          />
          <span v-if="errors.password" class="field-err">{{ errors.password }}</span>
        </div>

        <button class="btn btn--primary btn--lg auth__submit" :disabled="loading">
          {{ loading ? '登录中…' : '登 录' }}
        </button>

        <p class="auth__switch">
          还没有账号？<router-link to="/register" class="auth__link">立即注册</router-link>
        </p>
      </form>
    </div>
  </div>
</template>

<style scoped>
.auth {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(320px, 5fr) 7fr;
}
.auth__panel {
  background: var(--grad-primary);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--sp-10);
  position: relative;
  overflow: hidden;
}
.auth__panel::after {
  content: '';
  position: absolute;
  width: 460px;
  height: 460px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
  right: -160px;
  bottom: -180px;
}
.auth__panel::before {
  content: '';
  position: absolute;
  width: 260px;
  height: 260px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
  left: -80px;
  top: -90px;
}
.auth__brand {
  position: relative;
  z-index: 1;
  max-width: 360px;
}
.auth__mark {
  width: 52px;
  height: 52px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.18);
  backdrop-filter: blur(4px);
  font-size: 24px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: var(--sp-6);
}
.auth__slogan {
  font-family: var(--font-display);
  font-size: clamp(26px, 3.2vw, 38px);
  line-height: 1.25;
  letter-spacing: -0.01em;
  margin-bottom: var(--sp-4);
}
.auth__sub {
  opacity: 0.88;
  font-size: 14px;
  line-height: 1.7;
}
.auth__dots {
  display: flex;
  gap: 8px;
  margin-top: var(--sp-8);
}
.auth__dots i {
  width: 26px;
  height: 5px;
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.35);
}
.auth__dots i:first-child {
  background: #fff;
}

.auth__form-wrap {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--sp-8) var(--sp-5);
  background: var(--grad-soft);
}
.auth__form {
  width: min(400px, 100%);
  display: flex;
  flex-direction: column;
  gap: var(--sp-4);
  animation: rise-in 460ms var(--ease-standard) both;
}
.auth__title {
  font-family: var(--font-display);
  font-size: 26px;
  letter-spacing: -0.01em;
}
.auth__hint {
  color: var(--text-2);
  font-size: 13.5px;
  margin-top: -6px;
}
.auth__submit {
  margin-top: var(--sp-2);
}
.auth__switch {
  text-align: center;
  color: var(--text-2);
  font-size: 13.5px;
}
.auth__link {
  color: var(--c-primary-strong);
  font-weight: 600;
}
.auth__link:hover {
  text-decoration: underline;
}

@media (max-width: 760px) {
  .auth {
    grid-template-columns: 1fr;
  }
  .auth__panel {
    display: none;
  }
}
</style>
