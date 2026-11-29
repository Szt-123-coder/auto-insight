<script setup lang="ts">
import { toastState } from './toast'
</script>

<template>
  <Teleport to="body">
    <div class="ui-toast-host" aria-live="polite">
      <TransitionGroup name="ui-toast">
        <div
          v-for="t in toastState.items"
          :key="t.id"
          class="ui-toast"
          :class="`ui-toast--${t.type}`"
        >
          {{ t.text }}
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>

<style scoped>
.ui-toast-host {
  position: fixed;
  top: 20px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 1000;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  pointer-events: none;
}
.ui-toast {
  max-width: min(90vw, 480px);
  padding: 8px 16px;
  border-radius: var(--radius-md);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.12);
}
.ui-toast--error {
  color: var(--color-danger);
}
.ui-toast--success {
  color: var(--color-success);
}
.ui-toast-enter-from,
.ui-toast-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
.ui-toast-enter-active,
.ui-toast-leave-active {
  transition: all 0.2s;
}
</style>
