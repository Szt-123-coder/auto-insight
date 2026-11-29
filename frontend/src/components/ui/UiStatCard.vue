<script setup lang="ts">
/** KPI 指标卡 */
defineProps<{ label: string; value: string | number; unit?: string; hint?: string }>()
</script>

<template>
  <div class="ui-stat">
    <div class="ui-stat__label">{{ label }}</div>
    <div class="ui-stat__value">
      {{ value }}<span v-if="unit" class="ui-stat__unit">{{ unit }}</span>
    </div>
    <div v-if="hint" class="ui-stat__hint">{{ hint }}</div>
  </div>
</template>

<style scoped>
.ui-stat {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  padding: var(--space-4);
  min-width: 0;
}
.ui-stat__label {
  font-size: 13px;
  color: var(--color-text-secondary);
}
.ui-stat__value {
  margin-top: 6px;
  font-size: 26px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.ui-stat__unit {
  margin-left: 4px;
  font-size: 13px;
  font-weight: 400;
  color: var(--color-text-secondary);
}
.ui-stat__hint {
  margin-top: 2px;
  font-size: 12px;
  color: var(--color-text-placeholder);
}
</style>
