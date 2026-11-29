<script setup lang="ts">
withDefaults(defineProps<{ text?: string }>(), { text: '暂无数据' })
</script>

<template>
  <div class="ui-empty">
    <svg width="48" height="48" viewBox="0 0 48 48" fill="none" aria-hidden="true">
      <rect x="8" y="12" width="32" height="26" rx="4" stroke="currentColor" stroke-width="2" />
      <path d="M8 20h32M18 28h12" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
    </svg>
    <p>{{ text }}</p>
    <slot />
  </div>
</template>

<style scoped>
.ui-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  padding: 40px 16px;
  color: var(--color-text-placeholder);
  text-align: center;
}
.ui-empty p {
  margin: 0;
}
</style>
