<script setup>
defineProps({
  open: { type: Boolean, default: false },
  title: { type: String, default: '确认操作' },
  text: { type: String, default: '' },
  confirmText: { type: String, default: '确认' },
  danger: { type: Boolean, default: false },
  loading: { type: Boolean, default: false },
})
const emit = defineEmits(['close', 'confirm'])
</script>

<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="modal-mask" @click.self="emit('close')">
        <div class="modal" style="width: min(400px, 100%)">
          <div class="modal-head">
            <div class="modal-title">{{ title }}</div>
            <button class="modal-x" @click="emit('close')">✕</button>
          </div>
          <div class="muted" style="line-height: 1.7; white-space: pre-line">{{ text }}</div>
          <div class="modal-foot">
            <button class="btn btn--outlined" @click="emit('close')">取消</button>
            <button
              class="btn"
              :class="danger ? 'btn--danger' : 'btn--primary'"
              :disabled="loading"
              @click="emit('confirm')"
            >
              {{ loading ? '处理中…' : confirmText }}
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.modal-x {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  color: var(--text-3);
  font-size: 14px;
}
.modal-x:hover {
  background: var(--surface-2);
  color: var(--text-1);
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 200ms ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
