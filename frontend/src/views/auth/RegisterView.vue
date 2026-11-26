<script setup>
/** 注册（接口 #1）：成功后自动登录进入工作台 */
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { register } from '@/api/auth'
import { useUserStore } from '@/stores/user'
import { checkNickname, checkPassword, checkUsername } from '@/utils/validate'
import { toast } from '@/utils/toast'

const router = useRouter()
const user = useUserStore()

const form = reactive({ username: '', password: '', confirm: '', nickname: '' })
const errors = reactive({})
const loading = ref(false)

function validate() {
  errors.username = checkUsername(form.username) || ''
  errors.password = checkPassword(form.password) || ''
  errors.confirm = form.confirm !== form.password ? '两次输入的密码不一致' : ''
  errors.nickname = checkNickname(form.nickname) || ''
  return !errors.username && !errors.password && !errors.confirm && !errors.nickname
}

async function submit() {
  if (!validate()) return
  loading.value = true
  try {
    await register({ username: form.username, password: form.password, nickname: form.nickname || undefined })
    await user.login({ username: form.username, password: form.password })
    toast.success('注册成功，开始学习吧！')
    router.replace('/today')
  } catch {
    /* 拦截器已提示（重名 409 / 校验 400） */
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="reg">
    <form class="reg__card" @submit.prevent="submit">
      <router-link to="/today" class="reg__back">← 返回首页</router-link>
      <h2 class="auth__title">创建账号</h2>
      <p class="auth__hint">注册即拥有你的第一个学习计划</p>

      <div class="field">
        <label class="field-label">用户名</label>
        <input v-model.trim="form.username" class="input" :class="{ 'input--error': errors.username }"
          placeholder="4-20 位字母、数字或下划线" autocomplete="username" />
        <span v-if="errors.username" class="field-err">{{ errors.username }}</span>
      </div>

      <div class="field">
        <label class="field-label">昵称（可选）</label>
        <input v-model.trim="form.nickname" class="input" :class="{ 'input--error': errors.nickname }"
          placeholder="排行榜里展示的名字" />
        <span v-if="errors.nickname" class="field-err">{{ errors.nickname }}</span>
      </div>

      <div class="field">
        <label class="field-label">密码</label>
        <input v-model="form.password" type="password" class="input" :class="{ 'input--error': errors.password }"
          placeholder="6-32 位，同时包含字母与数字" autocomplete="new-password" />
        <span v-if="errors.password" class="field-err">{{ errors.password }}</span>
      </div>

      <div class="field">
        <label class="field-label">确认密码</label>
        <input v-model="form.confirm" type="password" class="input" :class="{ 'input--error': errors.confirm }"
          placeholder="再输入一次" autocomplete="new-password" />
        <span v-if="errors.confirm" class="field-err">{{ errors.confirm }}</span>
      </div>

      <button class="btn btn--primary btn--lg" :disabled="loading">
        {{ loading ? '注册中…' : '注 册' }}
      </button>
      <p class="auth__switch">
        已有账号？<router-link to="/login" class="auth__link">直接登录</router-link>
      </p>
    </form>
  </div>
</template>

<style scoped>
.reg {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--sp-6);
  background: var(--grad-soft);
}
.reg__card {
  width: min(420px, 100%);
  background: var(--surface);
  border-radius: var(--r-xl);
  box-shadow: var(--shadow-md);
  padding: var(--sp-8);
  display: flex;
  flex-direction: column;
  gap: var(--sp-4);
  animation: rise-in 460ms var(--ease-standard) both;
}
.reg__back {
  font-size: 13px;
  color: var(--text-3);
  align-self: flex-start;
}
.reg__back:hover {
  color: var(--c-primary-strong);
}
.auth__title {
  font-family: var(--font-display);
  font-size: 26px;
}
.auth__hint {
  color: var(--text-2);
  font-size: 13.5px;
  margin-top: -6px;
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
</style>
