<script setup>
/**
 * 单词导入（#15/#16）：提交后 1 秒轮询，SUCCESS/PARTIAL/FAILED 停止；
 * PARTIAL 展示失败行摘要（文档 12.5）。
 */
import { onBeforeUnmount, ref } from 'vue'
import { importProgress, listBooks, submitImport } from '@/api/book'
import { toast } from '@/utils/toast'

const books = ref([])
const bookId = ref('')
const file = ref(null)
const fileInput = ref(null)
const submitting = ref(false)
const task = ref(null) // { taskId, reused }
const progress = ref(null) // {status,total,processed,inserted,updated,failed,messages}
let timer = null

async function loadBooks() {
  const vo = await listBooks({ page: 1, size: 100 })
  books.value = vo.records || []
}
loadBooks()

function pickFile(e) {
  const f = e.target.files?.[0]
  if (!f) return
  if (f.size > 20 * 1024 * 1024) {
    toast.error('文件超过 20MB 上限')
    e.target.value = ''
    return
  }
  file.value = f
}

async function doSubmit() {
  if (!file.value) {
    toast.error('请先选择 .csv 或 .json 文件')
    return
  }
  submitting.value = true
  try {
    const vo = await submitImport(file.value, bookId.value || null)
    task.value = vo
    progress.value = { status: vo.status || 'QUEUED', total: 0, processed: 0, messages: [] }
    toast.success(vo.reused ? '24 小时内重复提交，已复用原任务' : '任务已受理，开始处理')
    startPoll()
  } catch (e) {
    if (e?.response?.status === 415) {
      // 编码/格式错误为同步 415，拦截器已提示
    }
  } finally {
    submitting.value = false
  }
}

function startPoll() {
  stopPoll()
  timer = setInterval(async () => {
    try {
      const vo = await importProgress(task.value.taskId)
      if (!vo) return
      progress.value = vo
      if (['SUCCESS', 'PARTIAL', 'FAILED'].includes(vo.status)) {
        stopPoll()
        if (vo.status === 'SUCCESS') toast.success(`导入完成：新增 ${vo.inserted}，更新 ${vo.updated}`)
        else if (vo.status === 'PARTIAL') toast.info('部分成功，请查看失败行摘要')
        else toast.error('导入失败')
      }
    } catch {
      stopPoll()
    }
  }, 1000)
}

function stopPoll() {
  if (timer) clearInterval(timer)
  timer = null
}

onBeforeUnmount(stopPoll)

const pct = () => {
  const p = progress.value
  if (!p || !p.total) return p?.status === 'SUCCESS' ? 100 : 0
  return Math.min(100, Math.round((p.processed / p.total) * 100))
}
</script>

<template>
  <div class="page stagger">
    <div class="page-head">
      <div>
        <h1 class="page-title">单词导入</h1>
        <p class="page-desc">CSV/JSON，UTF-8，≤20MB；表头含 spelling 列（phonetic_uk / definition 等可选）</p>
      </div>
    </div>

    <div class="card" style="padding: var(--sp-6)">
      <div class="field mb-4">
        <label class="field-label">导入目标词书（可选）</label>
        <select v-model="bookId" class="select" style="max-width: 380px">
          <option value="">仅入词库，不并入词书</option>
          <option v-for="b in books" :key="b.id" :value="b.id">{{ b.name }}（{{ b.wordCount }} 词）</option>
        </select>
        <span class="tiny mt-2">选了词书：入库后自动并入该词书（已关联的跳过，sort_no 接在末尾）</span>
      </div>

      <div class="field mb-4">
        <label class="field-label">数据文件</label>
        <input ref="fileInput" type="file" class="input" accept=".csv,.json" @change="pickFile" />
        <span v-if="file" class="tiny mt-2">已选择：{{ file.name }}（{{ (file.size / 1024).toFixed(1) }} KB）</span>
      </div>

      <button class="btn btn--primary" :disabled="submitting || !file" @click="doSubmit">
        {{ submitting ? '提交中…' : '提交导入任务' }}
      </button>
    </div>

    <!-- 任务进度 -->
    <div v-if="task" class="card mt-4" style="padding: var(--sp-6)">
      <div class="row row--between mb-4 wrap">
        <h3 class="sec">任务 {{ task.taskId.slice(0, 8) }}…</h3>
        <span class="badge" :class="{
          'badge--gray': ['QUEUED', 'RUNNING'].includes(progress?.status),
          'badge--green': progress?.status === 'SUCCESS',
          'badge--amber': progress?.status === 'PARTIAL',
          'badge--red': progress?.status === 'FAILED',
        }">
          {{ { QUEUED: '排队中', RUNNING: '处理中', SUCCESS: '成功', PARTIAL: '部分成功', FAILED: '失败' }[progress?.status] }}
        </span>
      </div>

      <div class="bar mb-4"><div class="bar__fill" :style="{ width: pct() + '%' }"></div></div>

      <div class="imp-stats" v-if="progress">
        <span>总数 <b class="num">{{ progress.total ?? 0 }}</b></span>
        <span>已处理 <b class="num">{{ progress.processed ?? 0 }}</b></span>
        <span class="ok">新增 <b class="num">{{ progress.inserted ?? 0 }}</b></span>
        <span>更新 <b class="num">{{ progress.updated ?? 0 }}</b></span>
        <span class="bad">失败 <b class="num">{{ progress.failed ?? 0 }}</b></span>
      </div>

      <div v-if="progress?.messages?.length" class="imp-msgs">
        <p class="tiny" style="margin-bottom: 6px">失败行摘要（最多保留 3 条）：</p>
        <p v-for="(m, i) in progress.messages" :key="i" class="imp-msg">{{ m }}</p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.sec {
  font-size: 15px;
  font-weight: 700;
}
.imp-stats {
  display: flex;
  gap: var(--sp-6);
  font-size: 13px;
  color: var(--text-2);
  flex-wrap: wrap;
}
.imp-stats b {
  color: var(--text-1);
  font-size: 15px;
}
.imp-stats .ok b {
  color: var(--c-success);
}
.imp-stats .bad b {
  color: var(--c-danger);
}
.imp-msgs {
  margin-top: var(--sp-4);
  background: #fdf6e7;
  border-radius: var(--r-md);
  padding: 12px 16px;
}
.imp-msg {
  font-size: 12.5px;
  color: #92610a;
  line-height: 1.7;
}
</style>
