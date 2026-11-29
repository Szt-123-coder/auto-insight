<script setup lang="ts">
/**
 * 按钮。支持 primary / default / text / danger 四种类型，loading 时自动禁用防重复提交。
 */
withDefaults(
  defineProps<{
    type?: 'primary' | 'default' | 'text' | 'danger'
    size?: 'sm' | 'md'
    loading?: boolean
    disabled?: boolean
    block?: boolean
    nativeType?: 'button' | 'submit'
  }>(),
  { type: 'default', size: 'md', nativeType: 'button' },
)
defineEmits<{ click: [e: MouseEvent] }>()
</script>

<template>
  <button
    :type="nativeType"
    class="ui-btn"
    :class="[`ui-btn--${type}`, `ui-btn--${size}`, { 'ui-btn--block': block }]"
    :disabled="disabled || loading"
    @click="$emit('click', $event)"
  >
    <span v-if="loading" class="ui-btn__spinner" aria-hidden="true" />
    <slot />
  </button>
</template>

<style scoped>
.ui-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: var(--color-surface);
  cursor: pointer;
  transition:
    background 0.15s,
    border-color 0.15s,
    color 0.15s;
  white-space: nowrap;
}
.ui-btn--md {
  height: 36px;
  padding: 0 16px;
}
.ui-btn--sm {
  height: 28px;
  padding: 0 10px;
  font-size: 13px;
}
.ui-btn--block {
  width: 100%;
}
.ui-btn:hover:not(:disabled) {
  border-color: var(--color-primary);
  color: var(--color-primary);
}
.ui-btn--primary {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: #fff;
}
.ui-btn--primary:hover:not(:disabled) {
  background: var(--color-primary-hover);
  color: #fff;
}
.ui-btn--danger {
  color: var(--color-danger);
}
.ui-btn--danger:hover:not(:disabled) {
  border-color: var(--color-danger);
  color: var(--color-danger);
}
.ui-btn--text {
  border-color: transparent;
  background: transparent;
  padding: 0 6px;
}
.ui-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}
.ui-btn__spinner {
  width: 14px;
  height: 14px;
  border: 2px solid currentColor;
  border-right-color: transparent;
  border-radius: 50%;
  animation: ui-spin 0.7s linear infinite;
}
@keyframes ui-spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
