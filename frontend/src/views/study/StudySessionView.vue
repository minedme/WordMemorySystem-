<script setup>
/**
 * 学习会话（接口 #23/#24/#25）：
 * - 进入即建会话（mode=new|review|random），sessionId=null 表示额度用尽/无到期（文档 9.4）
 * - 卡片先自评「认识/模糊/不认识」，点任一按钮后立刻揭示释义并提交该质量分，
 *   释义停在原地等用户点「继续」——不能点完就翻页，否则用户看不到答案
 * - 答案经 study store 串行提交；刷新自动恢复（sessionStorage + GET 会话）
 */
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useStudyStore } from '@/stores/study'
import EmptyState from '@/components/EmptyState.vue'

const route = useRoute()
const router = useRouter()
const study = useStudyStore()

const mode = computed(() => route.params.mode.toUpperCase()) // NEW | REVIEW | RANDOM
const phase = ref('loading') // loading | ready | empty | done
const emptyInfo = ref({})
/**
 * 已评判但还没翻页的卡：{ card, quality }。
 *
 * 为什么要有这一层：store.enqueue() 会把 cursor 前移，卡片会立刻换成下一张，
 * 释义根本来不及显示。所以把"已提交"和"已切页"拆开——提交后先定格展示当前卡，
 * 用户点「继续」才清掉定格。
 */
const frozen = ref(null)
const shownAt = ref(0)
const starting = ref(false)

/** 三档判断，对齐 SM-2 的常用分档：<3 重置、3 勉强、5 熟练 */
const JUDGES = [
  { quality: 1, label: '不认识', cls: 'g--bad', key: '1' },
  { quality: 3, label: '模糊', cls: 'g--mid', key: '2' },
  { quality: 5, label: '认识', cls: 'g--good', key: '3' },
]

/** 定格展示的卡（已提交时显示它，否则显示当前待判断的卡） */
const displayCard = computed(() => frozen.value?.card || study.currentCard)

const modeLabel = computed(
  () => ({ NEW: '新词', REVIEW: '复习', RANDOM: '随机' })[mode.value] || mode.value,
)

/** 空会话文案：三种模式的"没词可学"原因不同 */
const emptyMeta = computed(() => {
  if (mode.value === 'RANDOM') {
    return { icon: '🎲', title: '暂无可随机学习的单词', desc: '当前词书还没有单词，换一本词书再试' }
  }
  if (mode.value === 'NEW') {
    return {
      icon: '🎉',
      title: '今日新词额度已用完',
      desc: `今天已学 ${emptyInfo.value.todayCount ?? 0} 个词，明天继续保持`,
    }
  }
  return { icon: '🌤️', title: '暂无到期复习', desc: '过期的词才会出现在这里，可以先学新词' }
})

const judgeLabel = computed(() => {
  if (!frozen.value) return ''
  const hit = JUDGES.find((j) => j.quality === frozen.value.quality)
  return hit ? hit.label : ''
})

/** 本次作答的服务端结果（间隔/状态），异步回填，拿不到就显示"已提交" */
const frozenResult = computed(() => {
  if (!frozen.value) return null
  const id = frozen.value.card.id
  for (let i = study.results.length - 1; i >= 0; i--) {
    if (study.results[i].wordId === id) return study.results[i]
  }
  return null
})

async function begin(force = false) {
  if (starting.value) return
  if (!force && study.active && study.type === mode.value && !study.finished) {
    phase.value = 'ready'
    frozen.value = null
    shownAt.value = Date.now()
    return
  }
  starting.value = true
  try {
    const res = await study.start(mode.value)
    if (res.empty) {
      emptyInfo.value = res
      phase.value = 'empty'
      return
    }
    phase.value = 'ready'
    frozen.value = null
    shownAt.value = Date.now()
  } catch {
    // 提示由请求层统一给出
  } finally {
    starting.value = false
  }
}

/** 点「认识/模糊/不认识」：立即提交并定格展示释义 */
function judge(quality) {
  const card = study.currentCard
  if (!card || frozen.value) return
  frozen.value = { card, quality }
  study.enqueue(card, quality, Date.now() - shownAt.value)
}

/** 点「继续」：撤销定格，进入下一张；最后一张则进入完成页 */
function nextCard() {
  if (!frozen.value) return
  // 上一条还没落库就翻页会让卡片顺序与提交顺序错开，先停在原地等重试
  if (study.pending.some((p) => p.failed)) return
  frozen.value = null
  shownAt.value = Date.now()
  if (study.finished) phase.value = 'done'
}

function onKey(e) {
  if (phase.value !== 'ready') return
  const tag = (e.target?.tagName || '').toLowerCase()
  if (tag === 'input' || tag === 'textarea') return

  if (frozen.value) {
    if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault()
      nextCard()
    }
    return
  }
  const hit = JUDGES.find((j) => j.key === e.key)
  if (hit) {
    e.preventDefault()
    judge(hit.quality)
  }
}

const doneStats = computed(() => {
  const rs = study.results
  const mastered = rs.filter((r) => r.mastered).length
  const avgInterval = rs.length
    ? Math.round((rs.reduce((a, r) => a + (r.intervalDays || 0), 0) / rs.length) * 10) / 10
    : 0
  return { total: rs.length, mastered, avgInterval }
})

onMounted(async () => {
  if (study.pending.length && study.sessionId) {
    await study.restore()
    if (study.active) {
      phase.value = 'ready'
      frozen.value = null
      shownAt.value = Date.now()
      return
    }
  }
  await begin(true)
})

onMounted(() => window.addEventListener('keydown', onKey))
onBeforeUnmount(() => window.removeEventListener('keydown', onKey))
</script>

<template>
  <div class="page study">
    <!-- 顶部进度 -->
    <div class="study__top">
      <button class="btn btn--text" @click="router.push('/today')">← 退出</button>
      <div class="study__bar-wrap" v-if="phase === 'ready'">
        <div class="bar"><div class="bar__fill" :style="{ width: study.progress + '%' }"></div></div>
        <span class="tiny num">{{ study.cursor }} / {{ study.cards.length }}</span>
      </div>
      <span class="badge badge--cyan">{{ modeLabel }}</span>
    </div>

    <div v-if="phase === 'loading' || starting" class="skeleton study__card" style="height: 340px"></div>

    <!-- 空会话：额度用尽 / 无到期（sessionId=null，文档 9.4） -->
    <div v-else-if="phase === 'empty'" class="card study__card">
      <EmptyState :icon="emptyMeta.icon" :title="emptyMeta.title" :desc="emptyMeta.desc">
        <router-link class="btn btn--primary" to="/today">返回工作台</router-link>
      </EmptyState>
    </div>

    <!-- 完成 -->
    <div v-else-if="phase === 'done'" class="card study__card done stagger">
      <div class="done__emoji">{{ doneStats.mastered > 0 ? '🏅' : '💪' }}</div>
      <h2 class="study__title">{{ doneStats.total }} 个词已完成</h2>
      <div class="done__stats">
        <div class="done__stat"><b class="num">{{ doneStats.mastered }}</b><span>新掌握</span></div>
        <div class="done__stat"><b class="num">{{ doneStats.avgInterval }}</b><span>平均间隔(天)</span></div>
        <div class="done__stat"><b class="num">{{ study.cards.length }}</b><span>本次词数</span></div>
      </div>
      <div class="row mt-6 wrap" style="justify-content: center">
        <button class="btn btn--primary" @click="begin(true)">再来一组</button>
        <button class="btn btn--tonal" @click="router.push('/quiz')">来个小测验</button>
        <button class="btn btn--outlined" @click="router.push('/today')">返回工作台</button>
      </div>
    </div>

    <!-- 卡片流 -->
    <template v-else>
      <div v-if="study.pending.some((p) => p.failed)" class="retry card">
        <span>有答案没有提交成功，暂停在本卡</span>
        <button class="btn btn--primary btn--sm" @click="study.retry()">重试</button>
      </div>

      <div class="study__card card" :key="displayCard?.id" v-if="displayCard">
        <div class="card__phonetic">{{ displayCard.phoneticUk || displayCard.phoneticUs || '' }}</div>
        <h1 class="card__spell">{{ displayCard.spelling }}</h1>

        <!-- 未评判：三个判断按钮常驻，不先给答案 -->
        <div v-if="!frozen" class="judge">
          <button v-for="j in JUDGES" :key="j.quality" class="judge__btn" :class="j.cls" @click="judge(j.quality)">
            {{ j.label }}
            <kbd>{{ j.key }}</kbd>
          </button>
          <span class="tiny">先在心里回忆，点下面的判断，再看释义</span>
        </div>

        <!-- 已评判：揭示释义 + 本次结果 + 继续 -->
        <div v-else class="card__answer">
          <div class="judged">
            <span class="judged__tag" :class="frozen.quality >= 5 ? 'is-good' : frozen.quality >= 3 ? 'is-mid' : 'is-bad'">
              {{ judgeLabel }}
            </span>
            <span v-if="frozenResult" class="tiny">
              下次复习 <b class="num">{{ frozenResult.intervalDays }}</b> 天后
            </span>
            <span v-else class="tiny">已记录</span>
          </div>

          <p class="card__def">{{ displayCard.definition || '（暂无释义）' }}</p>
          <div v-if="displayCard.exampleEn" class="card__example">
            <p class="card__example-en">{{ displayCard.exampleEn }}</p>
            <p class="tiny">{{ displayCard.exampleCn }}</p>
          </div>

          <button class="btn btn--primary btn--lg judge__next" :disabled="study.pending.some((p) => p.failed)"
            @click="nextCard">
            继续 <kbd>Enter</kbd>
          </button>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.study {
  max-width: 680px;
}
.study__top {
  display: flex;
  align-items: center;
  gap: var(--sp-4);
  margin-bottom: var(--sp-5);
}
.study__bar-wrap {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 10px;
}
.study__bar-wrap .bar {
  flex: 1;
}
.study__card {
  padding: var(--sp-10) var(--sp-8);
  min-height: 340px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
}
.study__title {
  font-family: var(--font-display);
  font-size: 24px;
}
.card__phonetic {
  color: #7aa0ad;
  font-size: 15px;
  margin-bottom: 6px;
  min-height: 22px;
}
.card__spell {
  font-family: var(--font-display);
  font-size: clamp(30px, 6vw, 44px);
  letter-spacing: -0.01em;
  margin-bottom: var(--sp-6);
}
.judge {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 12px;
  margin-top: var(--sp-2);
}
.judge > .tiny {
  flex-basis: 100%;
  margin-top: 4px;
}
.judge__btn {
  min-width: 112px;
  height: 52px;
  border-radius: 14px;
  font-size: 15px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: transform var(--dur-fast) ease, filter var(--dur-fast) ease, background var(--dur-fast) ease;
}
.judge__btn:active {
  transform: scale(0.96);
}
.judge__btn kbd,
.judge__next kbd {
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  line-height: 1;
  padding: 3px 5px;
  border-radius: 5px;
  background: rgba(0, 0, 0, 0.08);
  opacity: 0.75;
}
.judge__next {
  margin-top: var(--sp-6);
}
.judged {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: var(--sp-4);
}
.judged__tag {
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 12.5px;
  font-weight: 700;
}
.judged__tag.is-good {
  background: rgba(8, 145, 178, 0.12);
  color: var(--c-primary-strong);
}
.judged__tag.is-mid {
  background: #fdf3e1;
  color: #b97a0d;
}
.judged__tag.is-bad {
  background: #fdecec;
  color: #c0362c;
}
.card__answer {
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.card__def {
  font-size: 17px;
  line-height: 1.7;
  color: var(--text-1);
  max-width: 480px;
}
.card__example {
  margin-top: var(--sp-4);
  padding: var(--sp-3) var(--sp-4);
  background: var(--surface-2);
  border-radius: var(--r-md);
  max-width: 480px;
}
.card__example-en {
  font-size: 13.5px;
  color: var(--text-1);
  line-height: 1.6;
  margin-bottom: 4px;
}
.g--good {
  background: var(--grad-btn);
  color: #fff;
  box-shadow: 0 4px 14px rgba(8, 145, 178, 0.3);
}
.g--good:hover {
  filter: brightness(1.06);
}
.g--mid {
  background: #fdf3e1;
  color: #b97a0d;
}
.g--mid:hover {
  background: #fbe9c8;
}
.g--bad {
  background: #fdecec;
  color: #c0362c;
}
.g--bad:hover {
  background: #fbdddd;
}
.retry {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: 12px 18px;
  margin-bottom: var(--sp-4);
  font-size: 13.5px;
  background: #fdf6e7;
  border-color: rgba(245, 158, 11, 0.4);
}
.done__emoji {
  font-size: 46px;
  margin-bottom: var(--sp-3);
}
.done__stats {
  display: flex;
  gap: var(--sp-8);
  margin-top: var(--sp-5);
}
.done__stat {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.done__stat b {
  font-size: 26px;
  color: var(--c-primary-strong);
  line-height: 1;
}
.done__stat span {
  font-size: 12px;
  color: var(--text-3);
}
.flip-enter-active {
  transition: all 260ms var(--ease-standard);
}
.flip-enter-from {
  opacity: 0;
  transform: translateY(8px);
}
</style>
