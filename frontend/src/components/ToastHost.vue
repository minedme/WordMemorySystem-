<script setup>
import { toastState } from '@/utils/toast'

const ICON = { error: '✕', success: '✓', info: 'i' }
</script>

<template>
  <Teleport to="body">
    <TransitionGroup name="toast" tag="div" class="toast-host">
      <div v-for="t in toastState.list" :key="t.id" class="toast" :class="`toast--${t.type}`">
        <span class="toast__icon">{{ ICON[t.type] || 'i' }}</span>
        <span class="toast__msg">{{ t.message }}</span>
      </div>
    </TransitionGroup>
  </Teleport>
</template>

<style scoped>
.toast-host {
  position: fixed;
  top: 18px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 100;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  pointer-events: none;
}
.toast {
  display: flex;
  align-items: center;
  gap: 10px;
  max-width: min(88vw, 460px);
  padding: 11px 18px;
  border-radius: 12px;
  background: #10222b;
  color: #fff;
  font-size: 13.5px;
  box-shadow: var(--shadow-md);
}
.toast__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  font-size: 11px;
  font-weight: 700;
  flex: none;
}
.toast--error .toast__icon { background: var(--c-danger); }
.toast--success .toast__icon { background: var(--c-success); }
.toast--info .toast__icon { background: var(--c-primary); }
.toast__msg { line-height: 1.4; }

.toast-enter-active { transition: all 260ms var(--ease-spring); }
.toast-leave-active { transition: all 200ms ease; }
.toast-enter-from { opacity: 0; transform: translateY(-14px); }
.toast-leave-to { opacity: 0; transform: translateY(-8px); }
</style>
