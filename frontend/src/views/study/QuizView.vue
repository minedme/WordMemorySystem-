<script setup>
/**
 * 测验（接口 #26-#28）：配置 → 逐题作答（即时判分）→ 交卷结果。
 *
 * 交互要点：
 * - 点下选项立即调 /gradings 判分，不做"全部答完再对答案"
 * - 判分后每个选项都标出它到底属于哪个单词、哪个释义，错选项也变成一次有效输入
 * - 拼写题给音标/首字母/字母数多条提示，例句要在点开后才能看（否则等于直接给答案）
 * - 成绩只认交卷接口；判分可以反复点，刷新重答不会刷高正确率
 */
import { computed, reactive, ref } from 'vue'
import { createQuiz, gradeAnswer, submitQuiz } from '@/api/quiz'
import ConfirmModal from '@/components/ConfirmModal.vue'
import EmptyState from '@/components/EmptyState.vue'
import { toast } from '@/utils/toast'
import { checkQuizCount } from '@/utils/validate'

const TYPES = [
  { value: 'EN_TO_CN', label: '英译中', desc: '看单词选释义，选完立刻告诉你每个释义属于哪个词' },
  { value: 'CN_TO_EN', label: '中译英', desc: '看释义选单词，选完立刻告诉你每个词的意思' },
  { value: 'SPELLING', label: '拼写', desc: '按释义与音标拼出单词，卡住可以逐条要提示' },
]

const phase = ref('config') // config | quiz | result
const config = reactive({ type: 'EN_TO_CN', count: 10 })
const countErr = ref('')
const configError = ref('')

const quiz = ref(null) // { sessionId, type, questions }
const idx = ref(0)
const answers = reactive({}) // wordId -> answer
const grades = reactive({}) // wordId -> 判分结果（本地缓存，切回上一题直接回显）
const checking = ref(false)
const submitting = ref(false)
const showSubmit = ref(false)
const result = ref(null)
const hintExpanded = ref(false)

const question = computed(() => quiz.value?.questions?.[idx.value])
const grade = computed(() => (question.value ? grades[question.value.wordId] : null))
const gradedCount = computed(() => Object.keys(grades).length)
const isSpelling = computed(() => question.value?.quizType === 'SPELLING')

const hints = computed(() => question.value?.hints || [])
/** 例句里通常直接含这个词，默认收起，避免提示等于答案 */
const visibleHints = computed(() =>
  hints.value.filter((h) => hintExpanded.value || h.key !== 'EXAMPLE'),
)
const hiddenHintCount = computed(() => hints.value.length - visibleHints.value.length)

async function startQuiz() {
  countErr.value = checkQuizCount(config.count) || ''
  if (countErr.value) return
  configError.value = ''
  try {
    const vo = await createQuiz({ type: config.type, count: Number(config.count) })
    quiz.value = vo
    idx.value = 0
    hintExpanded.value = false
    Object.keys(answers).forEach((k) => delete answers[k])
    Object.keys(grades).forEach((k) => delete grades[k])
    result.value = null
    phase.value = 'quiz'
  } catch (e) {
    const code = e?.code
    if (code === 40401) configError.value = '还没有学习计划，先去工作台创建一个吧'
    else if (code === 40002) configError.value = e.message || '先学几个单词再来测试'
    else configError.value = e?.message || '创建测验失败'
  }
}

function pickOption(opt) {
  const q = question.value
  if (!q || grades[q.wordId]) return
  answers[q.wordId] = String(opt.wordId)
  checkAnswer()
}

/** 判分：不落库，纯粹为了即时反馈 */
async function checkAnswer() {
  const q = question.value
  if (!q || grades[q.wordId] || checking.value) return
  const raw = answers[q.wordId]
  const answer = raw == null ? '' : String(raw).trim()
  if (!answer) {
    toast.info(isSpelling.value ? '先拼出单词再检查' : '先选一个选项')
    return
  }
  checking.value = true
  try {
    grades[q.wordId] = await gradeAnswer(quiz.value.sessionId, q.wordId, answer)
  } catch {
    // 会话过期/网络异常由请求层统一提示，这里放行让用户重试
  } finally {
    checking.value = false
  }
}

function go(delta) {
  const next = idx.value + delta
  if (next < 0 || next >= quiz.value.questions.length) return
  idx.value = next
  hintExpanded.value = false
}

function nextQ() {
  if (idx.value < quiz.value.questions.length - 1) go(1)
  else showSubmit.value = true
}

function optionResult(opt) {
  return grade.value?.options?.find((o) => String(o.wordId) === String(opt.wordId)) || null
}

function optionClass(opt) {
  const r = optionResult(opt)
  if (!grade.value) {
    return { 'option--on': answers[question.value.wordId] === String(opt.wordId) }
  }
  return {
    'option--correct': !!r?.correct,
    'option--wrong': !!r?.chosen && !r?.correct,
    'option--dim': !r?.correct && !r?.chosen,
  }
}

async function doSubmit() {
  showSubmit.value = false
  submitting.value = true
  try {
    const payload = quiz.value.questions.map((q) => ({
      wordId: q.wordId,
      answer: answers[q.wordId] ?? '',
    }))
    result.value = await submitQuiz(quiz.value.sessionId, payload)
    phase.value = 'result'
    toast.success('交卷成功')
  } catch {
    // 401/其他已由拦截器提示
  } finally {
    submitting.value = false
  }
}

function restart() {
  phase.value = 'config'
  quiz.value = null
  result.value = null
}
</script>

<template>
  <div class="page quiz">
    <!-- 配置 -->
    <div v-if="phase === 'config'" class="stagger">
      <div class="page-head">
        <div>
          <h1 class="page-title">小测验</h1>
          <p class="page-desc">只考你已经学过的词，选完立刻对答案</p>
        </div>
      </div>

      <div class="card config">
        <div class="row wrap" style="gap: 10px">
          <button v-for="t in TYPES" :key="t.value" class="chip"
            :class="{ 'chip--on': config.type === t.value }" @click="config.type = t.value">
            {{ t.label }}
          </button>
        </div>
        <p class="tiny mt-2">{{ TYPES.find((t) => t.value === config.type)?.desc }}</p>

        <div class="row mt-6" style="gap: var(--sp-3)">
          <label class="field" style="width: 120px">
            <span class="field-label">题量（1-50）</span>
            <input v-model.number="config.count" class="input" type="number" min="1" max="50" />
            <span v-if="countErr" class="field-err">{{ countErr }}</span>
          </label>
          <button class="btn btn--primary" style="align-self: flex-end" @click="startQuiz">开始测验</button>
        </div>

        <div v-if="configError" class="config__error">{{ configError }}</div>
      </div>
    </div>

    <!-- 答题 -->
    <div v-else-if="phase === 'quiz' && question" class="quiz__body">
      <div class="study__top">
        <button class="btn btn--text" @click="phase = 'config'">← 退出</button>
        <div class="bar grow">
          <div class="bar__fill" :style="{ width: (gradedCount / quiz.questions.length) * 100 + '%' }"></div>
        </div>
        <span class="tiny num">{{ gradedCount }} / {{ quiz.questions.length }}</span>
      </div>

      <div class="card quiz__card">
        <div class="quiz__head">
          <span class="badge badge--cyan">{{ TYPES.find((t) => t.value === question.quizType)?.label }}</span>
          <span class="tiny num">第 {{ idx + 1 }} 题</span>
        </div>
        <h2 class="quiz__prompt">{{ question.prompt }}</h2>

        <!-- 拼写题提示：音标常驻，例句按需展开 -->
        <div v-if="isSpelling && hints.length && !grade" class="hints">
          <span class="hints__label">提示</span>
          <span v-for="h in visibleHints" :key="h.key" class="hint">
            <span class="hint__k">{{ h.label }}</span>{{ h.value }}
          </span>
          <button v-if="hiddenHintCount > 0" class="hint hint--more" @click="hintExpanded = true">
            +{{ hiddenHintCount }} 条提示
          </button>
        </div>

        <!-- 选择题 -->
        <div v-if="question.options?.length" class="quiz__options stagger">
          <button v-for="opt in question.options" :key="opt.wordId" class="option" :class="optionClass(opt)"
            :disabled="!!grade || checking" @click="pickOption(opt)">
            <span class="option__row">
              <span class="option__text">{{ opt.text }}</span>
              <span v-if="optionResult(opt)?.correct" class="option__mark">正确答案</span>
              <span v-else-if="optionResult(opt)?.chosen" class="option__mark option__mark--bad">你选的</span>
            </span>
            <!-- 判分后逐个给出"这个选项属于哪个词 / 什么意思" -->
            <span v-if="optionResult(opt)" class="option__meta">
              <template v-if="question.quizType === 'EN_TO_CN'">
                <span class="option__k">这个释义属于</span>
                <b>{{ optionResult(opt).spelling }}</b>
              </template>
              <template v-else>
                <span class="option__k">这个词的意思是</span>
                <b>{{ optionResult(opt).definition || '—' }}</b>
              </template>
            </span>
          </button>
        </div>

        <!-- 拼写题 -->
        <div v-else class="quiz__spell">
          <input class="input quiz__spell-input" v-model.trim="answers[question.wordId]" :disabled="!!grade"
            :placeholder="checking ? '判分中…' : '按音标与释义拼出单词，回车检查'" autocomplete="off" spellcheck="false"
            @keyup.enter="grade ? nextQ() : checkAnswer()" />
          <button v-if="!grade" class="btn btn--primary btn--lg" :disabled="checking" @click="checkAnswer">
            {{ checking ? '判分中…' : '检查' }}
          </button>
        </div>

        <!-- 判分结果 -->
        <div v-if="grade" class="verdict" :class="grade.correct ? 'verdict--ok' : 'verdict--bad'">
          <span class="verdict__icon">{{ grade.correct ? '✓' : '✕' }}</span>
          <div class="verdict__body">
            <b>{{ grade.correct ? '答对了' : '答错了' }}</b>
            <span class="verdict__line">
              <template v-if="isSpelling">
                正确拼写：<b>{{ grade.correctAnswer }}</b>
                <template v-for="h in grade.hints || []" :key="h.key">
                  <span v-if="h.key === 'PHONETIC'" class="verdict__phonetic"> · {{ h.value }}</span>
                </template>
              </template>
              <template v-else>正确答案：<b>{{ grade.correctAnswer }}</b></template>
            </span>
          </div>
        </div>

        <div class="row row--between mt-6">
          <button class="btn btn--text" :disabled="idx === 0" @click="go(-1)">← 上一题</button>
          <button v-if="idx < quiz.questions.length - 1" class="btn" :class="grade ? 'btn--primary' : 'btn--outlined'"
            @click="nextQ">
            {{ grade ? '下一题' : '跳过本题' }}
          </button>
          <button v-else class="btn" :class="grade ? 'btn--primary' : 'btn--outlined'" @click="showSubmit = true">
            交卷
          </button>
        </div>
      </div>
    </div>

    <!-- 结果 -->
    <div v-else-if="phase === 'result' && result" class="card result stagger">
      <div class="result__ring">
        <svg viewBox="0 0 120 120">
          <circle cx="60" cy="60" r="52" fill="none" stroke="#eef2f5" stroke-width="10" />
          <circle cx="60" cy="60" r="52" fill="none" stroke="url(#rg)" stroke-width="10"
            stroke-linecap="round" :stroke-dasharray="`${(result.accuracy / 100) * 327} 327`"
            transform="rotate(-90 60 60)" />
          <defs>
            <linearGradient id="rg" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0%" stop-color="#22d3ee" />
              <stop offset="100%" stop-color="#155e75" />
            </linearGradient>
          </defs>
        </svg>
        <div class="result__num">
          <b class="num">{{ result.accuracy }}</b><span>%</span>
        </div>
      </div>
      <p class="muted">答对 {{ result.correct }} / {{ result.total }} 题</p>

      <div class="result__list">
        <div v-for="d in result.details" :key="d.wordId" class="result__item" :class="{ 'result__item--ok': d.correct }">
          <span>{{ d.correct ? '✓' : '✕' }}</span>
          <span class="result__ans">你的答案：{{ d.userAnswer || '—' }}</span>
          <span v-if="!d.correct" class="result__correct">正确：{{ d.correctAnswer }}</span>
        </div>
      </div>

      <div class="row mt-6" style="justify-content: center">
        <button class="btn btn--primary" @click="restart">再来一组</button>
        <router-link class="btn btn--outlined" to="/today">返回工作台</router-link>
      </div>
    </div>

    <ConfirmModal :open="showSubmit" title="确认交卷？"
      :text="`已答 ${gradedCount} / ${quiz?.questions?.length || 0} 题，未答的题按错误计。`"
      confirm-text="交卷" :loading="submitting" @close="showSubmit = false" @confirm="doSubmit" />

    <EmptyState v-if="phase === 'quiz' && !question" icon="😶" title="题目加载中" />
  </div>
</template>

<style scoped>
.quiz {
  max-width: 720px;
}
.config {
  padding: var(--sp-6);
}
.config__error {
  margin-top: var(--sp-4);
  padding: 12px 16px;
  border-radius: var(--r-md);
  background: #fdecec;
  color: #c0362c;
  font-size: 13.5px;
}
.study__top {
  display: flex;
  align-items: center;
  gap: var(--sp-4);
  margin-bottom: var(--sp-4);
}
.quiz__card {
  padding: var(--sp-8);
}
.quiz__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
}
.quiz__prompt {
  font-family: var(--font-display);
  font-size: clamp(22px, 4vw, 30px);
  margin: var(--sp-4) 0 var(--sp-6);
  line-height: 1.4;
}

/* 拼写题提示 */
.hints {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin: calc(var(--sp-3) * -1) 0 var(--sp-5);
}
.hints__label {
  font-size: 12px;
  color: var(--text-3);
  letter-spacing: 0.04em;
}
.hint {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 11px;
  border-radius: 999px;
  background: var(--c-primary-soft);
  color: var(--c-primary-strong);
  font-size: 12.5px;
  line-height: 1.5;
}
.hint__k {
  color: var(--text-3);
  font-size: 11.5px;
}
.hint--more {
  background: transparent;
  border: 1px dashed var(--outline);
  color: var(--text-3);
  cursor: pointer;
  transition: all var(--dur-fast) ease;
}
.hint--more:hover {
  border-color: var(--c-primary);
  color: var(--c-primary-strong);
}

/* 选项 */
.quiz__options {
  display: grid;
  gap: 10px;
}
.option {
  text-align: left;
  padding: 13px 18px;
  border-radius: var(--r-md);
  border: 1.5px solid var(--outline);
  font-size: 14.5px;
  line-height: 1.5;
  transition: all var(--dur-fast) ease;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.option:disabled {
  cursor: default;
}
.option:hover:not(:disabled) {
  border-color: var(--c-primary);
  background: var(--c-primary-soft);
}
.option__row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
}
.option__text {
  flex: 1;
}
.option--on {
  border-color: transparent;
  background: var(--grad-btn);
  color: #fff;
  font-weight: 600;
  box-shadow: 0 4px 14px rgba(8, 145, 178, 0.28);
}
.option--correct {
  border-color: #7fcdb3;
  background: #eaf8f2;
  color: #0b6b4c;
  font-weight: 600;
}
.option--wrong {
  border-color: #eda9a2;
  background: #fdecec;
  color: #b03127;
}
.option--dim {
  opacity: 0.62;
}
.option__mark {
  flex: none;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
  background: #d3f0e3;
  color: #0b6b4c;
  letter-spacing: 0.02em;
}
.option__mark--bad {
  background: #fadbd8;
  color: #b03127;
}
.option__meta {
  display: flex;
  align-items: baseline;
  gap: 6px;
  font-size: 12.5px;
  color: var(--text-2);
  flex-wrap: wrap;
}
.option__k {
  color: var(--text-3);
}
.option__meta b {
  color: var(--text-1);
  font-weight: 600;
}

/* 拼写输入 */
.quiz__spell {
  display: flex;
  gap: var(--sp-3);
  align-items: stretch;
}
.quiz__spell-input {
  height: 54px;
  font-size: 18px;
  text-align: center;
  font-family: var(--font-display);
  flex: 1;
}
/* 判分后只读：保留用户输入用于对照，但视觉上明确不可再改 */
.quiz__spell-input:disabled {
  background: #f7fafb;
  color: var(--text-2);
  cursor: not-allowed;
}

/* 判分结果条 */
.verdict {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  margin-top: var(--sp-5);
  padding: 13px 16px;
  border-radius: var(--r-md);
  animation: verdict-in var(--dur-base) ease both;
}
@keyframes verdict-in {
  from {
    opacity: 0;
    transform: translateY(4px);
  }
}
.verdict--ok {
  background: #eaf8f2;
  color: #0b6b4c;
}
.verdict--bad {
  background: #fdecec;
  color: #b03127;
}
.verdict__icon {
  flex: none;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
}
.verdict--ok .verdict__icon {
  background: #0f9d6f;
}
.verdict--bad .verdict__icon {
  background: #d1483c;
}
.verdict__body {
  display: flex;
  flex-direction: column;
  gap: 3px;
  font-size: 13.5px;
  min-width: 0;
}
.verdict__line {
  color: var(--text-2);
  font-size: 13px;
  word-break: break-word;
}
.verdict__line b {
  color: var(--text-1);
}
.verdict__phonetic {
  color: var(--text-3);
}

/* 结果页 */
.result {
  padding: var(--sp-8);
  display: flex;
  flex-direction: column;
  align-items: center;
}
.result__ring {
  position: relative;
  width: 150px;
  height: 150px;
}
.result__ring svg {
  width: 100%;
  height: 100%;
}
.result__num {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: baseline;
  justify-content: center;
  gap: 2px;
}
.result__num b {
  font-size: 34px;
  align-self: center;
}
.result__num span {
  color: var(--text-3);
}
.result__list {
  width: 100%;
  margin-top: var(--sp-6);
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.result__item {
  display: flex;
  align-items: baseline;
  gap: 10px;
  padding: 10px 14px;
  border-radius: var(--r-md);
  background: #fdecec;
  color: #9e3227;
  font-size: 13px;
  flex-wrap: wrap;
}
.result__item--ok {
  background: #e7f7f0;
  color: #0c8a62;
}
.result__item > span:first-child {
  font-weight: 700;
}
.result__ans {
  flex: 1;
  min-width: 200px;
}
.result__correct {
  font-weight: 600;
}

@media (max-width: 560px) {
  .quiz__spell {
    flex-direction: column;
  }
}
</style>
