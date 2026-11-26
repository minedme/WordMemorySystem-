/**
 * 学习会话状态（文档 12.3：当前会话 + 已答未提交队列；会话 ID 另存 sessionStorage）。
 *
 * 两条硬约定（文档 12.5）：
 * 1. 答案【逐个串行】提交——上一条返回后才发下一条，禁止并发（会覆盖 SM-2 进度）；
 * 2. 断线续答——未确认的答案持久在 sessionStorage，刷新后恢复会话继续提交。
 */
import { defineStore } from 'pinia'
import { createSession, getSession, submitAnswer } from '@/api/study'
import { toast } from '@/utils/toast'

const SS_KEY = 'wm_study_session'

function loadRaw() {
  try {
    return JSON.parse(sessionStorage.getItem(SS_KEY) || 'null')
  } catch {
    return null
  }
}

function defaultState() {
  return {
    sessionId: null,
    type: null, // NEW | REVIEW
    bookId: null,
    cards: [],
    cursor: 0, // 已确认 + 已入队的数量
    results: [], // 服务端确认的作答 {wordId, quality, status, intervalDays, mastered}
    pending: [], // 未确认队列 [{wordId, quality, durationMs, failed}]
    submitting: false,
  }
}

function persist(s) {
  sessionStorage.setItem(
    SS_KEY,
    JSON.stringify({
      sessionId: s.sessionId,
      type: s.type,
      pending: s.pending,
      results: s.results,
    }),
  )
}

export const useStudyStore = defineStore('study', {
  state: () => ({ ...defaultState(), ...loadRaw(), submitting: false }),

  getters: {
    active: (s) => !!s.sessionId && s.cards.length > 0,
    finished: (s) => !!s.sessionId && s.cursor >= s.cards.length && s.pending.length === 0,
    currentCard: (s) => s.cards[s.cursor] || null,
    progress: (s) => (s.cards.length ? Math.round((s.cursor / s.cards.length) * 100) : 0),
  },

  actions: {
    /**
     * 开始新会话；额度用尽/无到期时后端返回 sessionId=null（文档 9.4）。
     *
     * <p>type 在这里统一归一化成大写：后端枚举固定为 NEW/REVIEW（{@code @Pattern} 严格匹配、
     * 大小写敏感），而前端路由段习惯用小写（{@code /study/new}），两套写法混用极易漏转。
     * 收口到入口一次，所有调用点都不必再关心大小写。</p>
     */
    async start(type, limit) {
      this.reset()
      const normalized = String(type || '').toUpperCase()
      const vo = await createSession({ type: normalized, limit })
      if (!vo || !vo.sessionId) {
        return { empty: true, dailyLimit: vo?.dailyLimit, todayCount: vo?.todayCount }
      }
      this.sessionId = vo.sessionId
      this.type = vo.type
      this.bookId = vo.bookId
      this.cards = vo.cards || []
      this.cursor = 0
      this.results = []
      this.pending = []
      persist(this)
      return { empty: false, count: this.cards.length }
    },

    /** 刷新后恢复：会话 ID 与待提交队列来自 sessionStorage，卡片重新拉取 */
    async restore() {
      const raw = loadRaw()
      if (!raw?.sessionId) return false
      this.sessionId = raw.sessionId
      this.type = raw.type
      this.pending = raw.pending || []
      this.results = raw.results || []
      try {
        const vo = await getSession(raw.sessionId)
        this.cards = vo?.cards || []
        // 游标 = 服务端已确认 + 本地已判定未确认；只算 results 会把 pending 里的卡
        // 重新展示一次，用户再判一次就重复入队，同一张卡会被 SM-2 应用两次。
        this.cursor = Math.min(this.results.length + this.pending.length, this.cards.length)
        if (!this.cards.length) {
          // 会话已过期（Redis TTL 2h），清掉引导重新开始
          this.reset()
          return false
        }
        persist(this)
        if (this.pending.length) this.pump()
        return true
      } catch {
        this.reset()
        return false
      }
    },

    /** 入队并触发串行提交；UI 立即翻到下一张，结果异步回填 */
    enqueue(card, quality, durationMs) {
      this.pending.push({ wordId: card.id, quality, durationMs: durationMs || 0, failed: false })
      this.cursor = Math.min(this.cursor + 1, this.cards.length)
      persist(this)
      this.pump()
    },

    /** 串行泵：一次只发一条，失败则停下等待用户重试 */
    async pump() {
      if (this.submitting) return
      this.submitting = true
      try {
        while (this.pending.length) {
          const item = this.pending[0]
          try {
            const res = await submitAnswer(this.sessionId, {
              wordId: item.wordId,
              quality: item.quality,
              durationMs: item.durationMs,
            })
            this.pending.shift()
            item.failed = false
            this.results.push({
              wordId: item.wordId,
              quality: item.quality,
              status: res?.status,
              statusDesc: res?.statusDesc,
              intervalDays: res?.intervalDays,
              mastered: res?.mastered,
              todayCount: res?.todayCount,
              dailyLimit: res?.dailyLimit,
            })
            persist(this)
          } catch (e) {
            item.failed = true
            persist(this)
            if (e?.response?.status !== 401) {
              toast.error('答案提交失败，请点击重试')
            }
            break // 停泵，保持顺序
          }
        }
      } finally {
        this.submitting = false
      }
    },

    async retry() {
      const first = this.pending.find((p) => p.failed)
      if (first) first.failed = false
      this.pump()
    },

    /** 从生词本/学习页收藏（复习过的词手动加入） */
    reset() {
      Object.assign(this, defaultState())
      sessionStorage.removeItem(SS_KEY)
    },
  },
})
