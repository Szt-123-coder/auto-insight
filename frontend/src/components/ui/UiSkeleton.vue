<script setup lang="ts">
withDefaults(defineProps<{ rows?: number; height?: string }>(), { rows: 3 })
</script>

<template>
  <div v-if="height" class="ui-skeleton__block" :style="{ height }" />
  <div v-else class="ui-skeleton">
    <div
      v-for="i in rows"
      :key="i"
      class="ui-skeleton__line"
      :style="{ width: i === rows ? '60%' : '100%' }"
    />
  </div>
</template>

<style scoped>
.ui-skeleton {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.ui-skeleton__line,
.ui-skeleton__block {
  height: 14px;
  border-radius: var(--radius-sm);
  background: linear-gradient(
    90deg,
    var(--color-surface-muted) 25%,
    var(--color-border) 37%,
    var(--color-surface-muted) 63%
  );
  background-size: 400% 100%;
  animation: shimmer 1.4s ease infinite;
}
@keyframes shimmer {
  0% {
    background-position: 100% 50%;
  }
  100% {
    background-position: 0 50%;
  }
}
</style>
