<script setup lang="ts">
withDefaults(
  defineProps<{
    type?: 'default' | 'primary' | 'success' | 'warning' | 'danger'
    clickable?: boolean
  }>(),
  { type: 'default' },
)
defineEmits<{ click: [] }>()
</script>

<template>
  <span
    class="ui-tag"
    :class="[`ui-tag--${type}`, { 'ui-tag--clickable': clickable }]"
    :role="clickable ? 'button' : undefined"
    :tabindex="clickable ? 0 : undefined"
    @click="clickable && $emit('click')"
    @keydown.enter="clickable && $emit('click')"
  >
    <slot />
  </span>
</template>

<style scoped>
.ui-tag {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 12px;
  background: var(--color-surface-muted);
  color: var(--color-text-secondary);
  border: 1px solid var(--color-border);
  white-space: nowrap;
}
.ui-tag--primary {
  background: var(--color-primary-soft);
  color: var(--color-primary);
  border-color: transparent;
}
.ui-tag--success {
  color: var(--color-success);
}
.ui-tag--warning {
  color: var(--color-warning);
}
.ui-tag--danger {
  color: var(--color-danger);
}
.ui-tag--clickable {
  cursor: pointer;
}
.ui-tag--clickable:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}
</style>
