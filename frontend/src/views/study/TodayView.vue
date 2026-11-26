<script setup>
/**
 * 今日学习工作台：计划管理（#18-#22）+ 学习/复习/测验入口 + 打卡（#33/#35）+ 复习队列简报（#28）
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { checkIn, checkInSummary } from '@/api/social'
import { createPlan, finishPlan, myPlan, planProgress, reviewSummary, updatePlan } from '@/api/study'
import { listBooks } from '@/api/book'
import { useStudyStore } from '@/stores/study'
import { useUserStore } from '@/stores/user'
import ConfirmModal from '@/components/ConfirmModal.vue'
import { today, weekday } from '@/utils/format'
import { toast } from '@/utils/toast'
import { checkNewLimit, checkReviewLimit } from '@/utils/validate'

const router = useRouter()
const user = useUserStore()
const study = useStudyStore()

const plan = ref(null)
const progress = ref(null)
const review = ref(null)
const summary = ref(null)
const loading = ref(true)

// 建计划
const showCreate = ref(false)
const creating = ref(false)
const form = reactive({ bookId: '', dailyNewLimit: 20, dailyReviewLimit: 50 })
const bookOptions = ref([])
const formErr = reactive({ bookId: '', dailyNewLimit: '', dailyReviewLimit: '' })

// 改限额 / 结束计划
const editing = ref(false)
const editForm = reactive({ dailyNewLimit: 20, dailyReviewLimit: 50 })
const editErr = reactive({ dailyNewLimit: '', dailyReviewLimit: '' })
const showFinish = ref(false)
const finishing = ref(false)
const checking = ref(false)

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 12) return '早上好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

async function load() {
  loading.value = true
  try {
    plan.value = await myPlan().catch(() => null)
    const tasks = [reviewSummary(), checkInSummary()]
    if (plan.value) tasks.push(planProgress(plan.value.id))
    const [rv, sum, pg] = await Promise.all(tasks)
    review.value = rv
    summary.value = sum
    progress.value = pg || null
    if (plan.value) {
      editForm.dailyNewLimit = plan.value.dailyNewLimit
      editForm.dailyReviewLimit = plan.value.dailyReviewLimit
    }
  } finally {
    loading.value = false
  }
}

async function openCreate() {
  showCreate.value = true
  if (!bookOptions.value.length) {
    const vo = await listBooks({ page: 1, size: 100 })
    bookOptions.value = vo.records || []
  }
}

async function doCreate() {
  formErr.bookId = form.bookId ? '' : '请选择一本词书'
  formErr.dailyNewLimit = checkNewLimit(form.dailyNewLimit) || ''
  formErr.dailyReviewLimit = checkReviewLimit(form.dailyReviewLimit) || ''
  if (formErr.bookId || formErr.dailyNewLimit || formErr.dailyReviewLimit) return
  creating.value = true
  try {
    await createPlanQuiet()
    showCreate.value = false
    toast.success('计划已创建')
    await load()
  } finally {
    creating.value = false
  }
}

async function createPlanQuiet() {
  return createPlan({
    bookId: Number(form.bookId),
    dailyNewLimit: Number(form.dailyNewLimit),
    dailyReviewLimit: Number(form.dailyReviewLimit),
  })
}

async function saveLimits() {
  editErr.dailyNewLimit = checkNewLimit(editForm.dailyNewLimit) || ''
  editErr.dailyReviewLimit = checkReviewLimit(editForm.dailyReviewLimit) || ''
  if (editErr.dailyNewLimit || editErr.dailyReviewLimit) return
  await updatePlan(plan.value.id, {
    dailyNewLimit: Number(editForm.dailyNewLimit),
    dailyReviewLimit: Number(editForm.dailyReviewLimit),
  })
  editing.value = false
  toast.success('限额已更新')
  await load()
}

async function doFinish() {
  finishing.value = true
  try {
    await finishPlan(plan.value.id)
    showFinish.value = false
    toast.success('计划已结束，进度保留')
    study.reset()
    await load()
  } finally {
    finishing.value = false
  }
}

async function doCheckIn() {
  checking.value = true
  try {
    const res = await checkIn()
    toast.success(res?.alreadyChecked ? '今天已经打过卡啦' : '打卡成功，继续保持！')
    summary.value = res
  } finally {
    checking.value = false
  }
}

async function goStudy(mode) {
  try {
    const res = await study.start(mode)
    if (res.empty) {
      const tips = {
        new: '今日新词额度已用完，明天再来',
        review: '暂无到期复习',
        random: '当前词书还没有单词可抽',
      }
      toast.info(tips[mode] || '暂时没有可学习的词')
      return
    }
    router.push(`/study/${mode}`)
  } catch {
    // 提示已由请求层统一弹出，这里只吞掉拒绝，避免控制台多一条未处理错误
  }
}

/** 恢复未完成会话 */
async function resume() {
  const ok = await study.restore()
  if (ok) router.push(`/study/${study.type.toLowerCase()}`)
}

onMounted(async () => {
  await load()
  if (study.pending.length || (study.sessionId && !study.finished)) {
    // 有未完成会话时轻提示
  }
})
</script>

<template>
  <div class="page stagger">
    <div class="page-head">
      <div>
        <h1 class="page-title">{{ greeting }}，{{ user.nickname }}</h1>
        <p class="page-desc">{{ today() }} 星期{{ weekday(today()) }} · 坚持就是复利</p>
      </div>
    </div>

    <!-- 恢复会话横幅 -->
    <button v-if="study.sessionId && !study.finished" class="resume card" @click="resume">
      <span class="resume__dot"></span>
      有一组未完成的{{ study.type === 'NEW' ? '新词' : '复习' }}（已答 {{ study.results.length }}/{{ study.cards.length }}）
      <b>继续学习 →</b>
    </button>

    <div v-if="loading" class="dash-grid">
      <div class="skeleton" style="height: 210px"></div>
      <div class="skeleton" style="height: 210px"></div>
      <div class="skeleton" style="height: 210px"></div>
    </div>

    <div v-else class="dash-grid">
      <!-- 计划卡 -->
      <section class="card plan card--tint">
        <template v-if="plan">
          <div class="row row--between">
            <span class="badge badge--cyan">进行中</span>
            <button class="btn btn--text btn--sm" @click="showFinish = true">结束计划</button>
          </div>
          <h2 class="plan__book">{{ plan.bookName }}</h2>
          <template v-if="progress">
            <div class="bar mt-3"><div class="bar__fill" :style="{ width: (progress.percent || 0) + '%' }"></div></div>
            <div class="plan__nums">
              <span>已学 <b class="num">{{ progress.learned }}</b>/{{ progress.total }}</span>
              <span>掌握 <b class="num">{{ progress.mastered }}</b></span>
              <span>{{ progress.percent || 0 }}%</span>
            </div>
          </template>
          <div class="plan__limits muted">
            每日新词 {{ plan.dailyNewLimit }} · 每日复习 {{ plan.dailyReviewLimit }}
            <button class="btn btn--text btn--sm" @click="editing = !editing">{{ editing ? '收起' : '修改' }}</button>
          </div>
          <div v-if="editing" class="plan__edit">
            <label class="field">
              <input v-model.number="editForm.dailyNewLimit" class="input" type="number" min="5" max="100" />
              <span v-if="editErr.dailyNewLimit" class="field-err">{{ editErr.dailyNewLimit }}</span>
            </label>
            <label class="field">
              <input v-model.number="editForm.dailyReviewLimit" class="input" type="number" min="10" max="500" />
              <span v-if="editErr.dailyReviewLimit" class="field-err">{{ editErr.dailyReviewLimit }}</span>
            </label>
            <button class="btn btn--primary btn--sm" @click="saveLimits">保存</button>
          </div>
        </template>
        <template v-else>
          <span class="badge badge--gray">未开始</span>
          <h2 class="plan__book">创建你的学习计划</h2>
          <p class="muted" style="line-height: 1.7">
            选一本词书，设定每天的新词与复习量，剩下的交给间隔重复算法。
          </p>
          <button class="btn btn--primary plan__cta" @click="openCreate">选择词书开始</button>
        </template>
      </section>

      <!-- 学习入口 -->
      <section class="card actions">
        <h3 class="actions__title">今天学什么</h3>
        <button class="action" :disabled="!plan" @click="goStudy('new')">
          <span class="action__icon" style="background: var(--grad-btn)">✦</span>
          <span class="grow" style="text-align: left">
            <b>学习新词</b>
            <span class="tiny" style="display: block">
              {{ plan ? `每日上限 ${plan.dailyNewLimit} 词` : '需要先创建计划' }}
            </span>
          </span>
          <span class="action__arrow">→</span>
        </button>
        <button class="action" :disabled="!plan" @click="goStudy('review')">
          <span class="action__icon" style="background: linear-gradient(135deg,#f7b733,#f59e0b)">⏰</span>
          <span class="grow" style="text-align: left">
            <b>到期复习</b>
            <span class="tiny" style="display: block">
              {{ review ? `待复习 ${review.pending ?? 0} · 逾期 ${review.overdue ?? 0}` : '—' }}
            </span>
          </span>
          <span class="action__arrow">→</span>
        </button>
        <button class="action" :disabled="!plan" @click="goStudy('random')">
          <span class="action__icon" style="background: linear-gradient(135deg,#22d3ee,#0e7490)">🎲</span>
          <span class="grow" style="text-align: left">
            <b>随机学习</b>
            <span class="tiny" style="display: block">从词书随机抽 20 词，不占每日新词额度</span>
          </span>
          <span class="action__arrow">→</span>
        </button>
        <button class="action" @click="router.push('/quiz')">
          <span class="action__icon" style="background: linear-gradient(135deg,#a78bfa,#7c5cf0)">🎯</span>
          <span class="grow" style="text-align: left">
            <b>小测验</b>
            <span class="tiny" style="display: block">选择题 / 拼写，检验记忆效果</span>
          </span>
          <span class="action__arrow">→</span>
        </button>
      </section>

      <!-- 打卡 -->
      <section class="card checkin">
        <div class="row row--between mb-4">
          <h3 class="actions__title">打卡</h3>
          <button class="btn btn--primary btn--sm" :disabled="checking || summary?.todayChecked" @click="doCheckIn">
            {{ summary?.todayChecked ? '今日已打卡' : '打卡' }}
          </button>
        </div>
        <div class="checkin__row" v-if="summary">
          <div class="checkin__num"><b class="num">{{ summary.currentStreak }}</b><span>连续天数</span></div>
          <div class="checkin__num"><b class="num">{{ summary.monthDays }}</b><span>本月</span></div>
          <div class="checkin__num"><b class="num">{{ summary.totalDays }}</b><span>累计</span></div>
        </div>
        <router-link to="/stats" class="btn btn--text btn--sm mt-3" style="align-self: flex-start">
          查看打卡月历 →
        </router-link>
      </section>
    </div>

    <!-- 创建计划 -->
    <Teleport to="body">
      <div v-if="showCreate" class="modal-mask" @click.self="showCreate = false">
        <div class="modal">
          <div class="modal-head">
            <div class="modal-title">创建学习计划</div>
            <button class="modal-x" @click="showCreate = false">✕</button>
          </div>
          <div class="field mb-4">
            <label class="field-label">词书</label>
            <select v-model="form.bookId" class="select" :class="{ 'input--error': formErr.bookId }">
              <option value="" disabled>选择一本词书</option>
              <option v-for="b in bookOptions" :key="b.id" :value="b.id">
                {{ b.name }}（{{ b.wordCount }} 词）
              </option>
            </select>
            <span v-if="formErr.bookId" class="field-err">{{ formErr.bookId }}</span>
          </div>
          <div class="row" style="gap: var(--sp-4)">
            <div class="field grow">
              <label class="field-label">每日新词（5-100）</label>
              <input v-model.number="form.dailyNewLimit" class="input" type="number" min="5" max="100" />
              <span v-if="formErr.dailyNewLimit" class="field-err">{{ formErr.dailyNewLimit }}</span>
            </div>
            <div class="field grow">
              <label class="field-label">每日复习（10-500）</label>
              <input v-model.number="form.dailyReviewLimit" class="input" type="number" min="10" max="500" />
              <span v-if="formErr.dailyReviewLimit" class="field-err">{{ formErr.dailyReviewLimit }}</span>
            </div>
          </div>
          <p class="tiny mt-3">同一时间只有一个进行中的计划；换词书会自动结束旧计划，已学进度保留。</p>
          <div class="modal-foot">
            <button class="btn btn--outlined" @click="showCreate = false">取消</button>
            <button class="btn btn--primary" :disabled="creating" @click="doCreate">
              {{ creating ? '创建中…' : '开始学习之旅' }}
            </button>
          </div>
        </div>
      </div>
    </Teleport>

    <ConfirmModal
      :open="showFinish"
      title="结束当前计划？"
      text="结束后不再安排新词，但已学单词的到期复习仍会保留。"
      confirm-text="结束计划"
      danger
      :loading="finishing"
      @close="showFinish = false"
      @confirm="doFinish"
    />
  </div>
</template>

<style scoped>
.dash-grid {
  display: grid;
  grid-template-columns: 1.2fr 1.2fr 1fr;
  gap: var(--sp-4);
  align-items: stretch;
}
.plan {
  padding: var(--sp-6);
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}
.plan__book {
  font-family: var(--font-display);
  font-size: 20px;
  margin: var(--sp-3) 0;
}
.plan__nums {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
  color: var(--text-2);
  margin-top: 8px;
}
.plan__nums b {
  color: var(--c-primary-strong);
  font-size: 14px;
}
.plan__limits {
  margin-top: auto;
  padding-top: var(--sp-4);
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
}
.plan__edit {
  display: grid;
  grid-template-columns: 1fr 1fr auto;
  gap: var(--sp-3);
  margin-top: var(--sp-3);
  align-items: start;
}
.plan__cta {
  margin-top: var(--sp-5);
  align-self: flex-start;
}

.actions {
  padding: var(--sp-6);
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}
.actions__title {
  font-size: 15px;
  font-weight: 700;
  margin-bottom: 4px;
}
.action {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border-radius: var(--r-md);
  border: 1.5px solid var(--outline);
  transition: all var(--dur-fast) ease;
  text-align: left;
}
.action:hover:not(:disabled) {
  border-color: var(--c-primary);
  background: var(--c-primary-soft);
  transform: translateX(2px);
}
.action:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.action__icon {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  color: #fff;
  font-size: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}
.action b {
  font-size: 14px;
  display: block;
}
.action__arrow {
  color: var(--text-3);
}

.checkin {
  padding: var(--sp-6);
  display: flex;
  flex-direction: column;
}
.checkin__row {
  display: flex;
  justify-content: space-between;
  padding: var(--sp-3) 0;
}
.checkin__num {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  flex: 1;
}
.checkin__num b {
  font-size: 24px;
  color: var(--c-primary-strong);
  line-height: 1;
}
.checkin__num span {
  font-size: 11.5px;
  color: var(--text-3);
}

.resume {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 13px 18px;
  margin-bottom: var(--sp-4);
  color: var(--text-1);
  font-size: 13.5px;
  cursor: pointer;
  border-color: rgba(8, 145, 178, 0.35);
  background: var(--c-primary-soft);
}
.resume:hover {
  box-shadow: var(--shadow-md);
}
.resume b {
  color: var(--c-primary-strong);
  margin-left: auto;
}
.resume__dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: var(--c-primary);
  animation: pulse 1.6s infinite;
  flex: none;
}
@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.35; }
}
.modal-x {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  color: var(--text-3);
}
.modal-x:hover {
  background: var(--surface-2);
}

@media (max-width: 960px) {
  .dash-grid {
    grid-template-columns: 1fr;
  }
}
</style>
