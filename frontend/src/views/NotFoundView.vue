<script setup>
import { useRouter } from 'vue-router'
const router = useRouter()
</script>

<template>
  <div class="nf">
    <h1 class="nf__code num">404</h1>
    <p class="nf__text">这个页面还没被记住</p>
    <router-link to="/today" class="btn btn--primary">回到学习工作台</router-link>
  </div>
</template>

<style scoped>
.nf {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--sp-4);
  background: var(--grad-soft);
}
.nf__code {
  font-size: 84px;
  font-weight: 700;
  background: var(--grad-primary);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  line-height: 1;
}
.nf__text {
  color: var(--text-2);
}
</style>
