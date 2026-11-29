<script setup lang="ts">
// 注意：布尔 prop 未传时 Vue 会转换为 false，所以默认值必须显式声明
withDefaults(defineProps<{ title?: string; subtitle?: string; padding?: boolean }>(), {
  padding: true,
})
</script>

<template>
  <section class="ui-card" :class="{ 'ui-card--flush': padding === false }">
    <header v-if="title || $slots.extra" class="ui-card__header">
      <div>
        <h3 class="ui-card__title">{{ title }}</h3>
        <p v-if="subtitle" class="ui-card__subtitle">{{ subtitle }}</p>
      </div>
      <slot name="extra" />
    </header>
    <div class="ui-card__body"><slot /></div>
  </section>
</template>

<style scoped>
.ui-card {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  min-width: 0;
}
.ui-card__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  padding: var(--space-4) var(--space-4) 0;
}
.ui-card__title {
  font-size: 15px;
  font-weight: 600;
}
.ui-card__subtitle {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--color-text-secondary);
}
.ui-card__body {
  padding: var(--space-4);
}
.ui-card--flush .ui-card__body {
  padding: 0;
}
</style>
