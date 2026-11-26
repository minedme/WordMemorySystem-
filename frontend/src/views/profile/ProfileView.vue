<script setup>
/** 个人中心（接口 #4/#5/#6）：资料 + 改密（204 后强制重新登录，文档 9.1） */
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { changePassword, updateMe } from '@/api/auth'
import { useUserStore } from '@/stores/user'
import ConfirmModal from '@/components/ConfirmModal.vue'
import { fmtDateTime } from '@/utils/format'
import { toast } from '@/utils/toast'
import { checkNickname, checkPassword } from '@/utils/validate'

const router = useRouter()
const user = useUserStore()

const profile = reactive({ nickname: '', avatar: '' })
const savingProfile = ref(false)
const profileErr = reactive({ nickname: '' })

const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const pwdErr = reactive({})
const savingPwd = ref(false)
const showLogout = ref(false)
const loggingOut = ref(false)

async function saveProfile() {
  profileErr.nickname = checkNickname(profile.nickname) || ''
  if (profileErr.nickname) return
  savingProfile.value = true
  try {
    const vo = await updateMe({
      nickname: profile.nickname || undefined,
      avatar: profile.avatar || undefined,
    })
    toast.success('资料已更新')
    if (vo) user.userInfo = vo
  } finally {
    savingProfile.value = false
  }
}

async function savePwd() {
  pwdErr.old = pwd.oldPassword ? '' : '原密码不能为空'
  pwdErr.new = checkPassword(pwd.newPassword) || ''
  pwdErr.confirm = pwd.confirm !== pwd.newPassword ? '两次输入不一致' : ''
  if (pwdErr.old || pwdErr.new || pwdErr.confirm) return
  savingPwd.value = true
  try {
    await changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    toast.success('密码已修改，请重新登录')
    user.reset() // 改密后全部令牌失效
    router.replace({ name: 'login' })
  } catch (e) {
    // 400 原密码错误等已由拦截器提示
  } finally {
    savingPwd.value = false
  }
}

async function doLogout() {
  loggingOut.value = true
  try {
    await user.logout()
    router.replace({ name: 'login' })
  } finally {
    loggingOut.value = false
  }
}

onMounted(() => {
  user.refreshProfile().then((vo) => {
    profile.nickname = vo.nickname || ''
    profile.avatar = vo.avatar || ''
  })
})
</script>

<template>
  <div class="page profile stagger">
    <div class="two-col">
      <section class="card" style="padding: var(--sp-6)">
        <div class="row mb-6" style="gap: 14px">
          <span class="big-avatar">{{ user.nickname.slice(0, 1) }}</span>
          <div>
            <h2 style="font-size: 18px">{{ user.userInfo?.nickname || user.userInfo?.username }}</h2>
            <p class="tiny">@{{ user.userInfo?.username }} · 注册于 {{ fmtDateTime(user.userInfo?.gmtCreate) }}</p>
          </div>
          <span class="badge badge--cyan">{{ user.isAdmin ? '管理员' : '成员' }}</span>
        </div>

        <h3 class="sec mb-4">基本资料</h3>
        <div class="field mb-4">
          <label class="field-label">昵称</label>
          <input v-model.trim="profile.nickname" class="input" placeholder="排行榜展示的名字" />
          <span v-if="profileErr.nickname" class="field-err">{{ profileErr.nickname }}</span>
        </div>
        <div class="field mb-4">
          <label class="field-label">头像地址（可选）</label>
          <input v-model.trim="profile.avatar" class="input" placeholder="/avatar/default.png" />
        </div>
        <button class="btn btn--primary" :disabled="savingProfile" @click="saveProfile">
          {{ savingProfile ? '保存中…' : '保存资料' }}
        </button>
      </section>

      <section class="card" style="padding: var(--sp-6); align-self: start">
        <h3 class="sec mb-4">修改密码</h3>
        <p class="tiny mb-4">修改成功后所有设备都需要重新登录</p>
        <div class="field mb-4">
          <label class="field-label">原密码</label>
          <input v-model="pwd.oldPassword" type="password" class="input" autocomplete="current-password" />
          <span v-if="pwdErr.old" class="field-err">{{ pwdErr.old }}</span>
        </div>
        <div class="field mb-4">
          <label class="field-label">新密码</label>
          <input v-model="pwd.newPassword" type="password" class="input" placeholder="6-32 位，含字母与数字"
            autocomplete="new-password" />
          <span v-if="pwdErr.new" class="field-err">{{ pwdErr.new }}</span>
        </div>
        <div class="field mb-6">
          <label class="field-label">确认新密码</label>
          <input v-model="pwd.confirm" type="password" class="input" autocomplete="new-password" />
          <span v-if="pwdErr.confirm" class="field-err">{{ pwdErr.confirm }}</span>
        </div>
        <button class="btn btn--primary" :disabled="savingPwd" @click="savePwd">
          {{ savingPwd ? '提交中…' : '修改密码' }}
        </button>

        <button class="btn btn--danger mt-6" style="width: 100%" @click="showLogout = true">退出登录</button>
      </section>
    </div>

    <ConfirmModal :open="showLogout" title="退出登录" text="退出后需要重新登录才能继续学习。"
      confirm-text="退出" danger :loading="loggingOut" @close="showLogout = false" @confirm="doLogout" />
  </div>
</template>

<style scoped>
.two-col {
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  gap: var(--sp-4);
  align-items: start;
}
.big-avatar {
  width: 56px;
  height: 56px;
  border-radius: 18px;
  background: var(--grad-primary);
  color: #fff;
  font-size: 24px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 18px rgba(8, 145, 178, 0.3);
}
.sec {
  font-size: 15px;
  font-weight: 700;
}
@media (max-width: 860px) {
  .two-col {
    grid-template-columns: 1fr;
  }
}
</style>
