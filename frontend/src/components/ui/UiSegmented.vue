<script setup lang="ts" generic="T extends string | number">
/** 分段选择器（泛型组件：选项值类型由使用方推断） */
defineProps<{ options: { label: string; value: T }[] }>()
const model = defineModel<T>({ required: true })
</script>

<template>
  <div class="ui-seg" role="tablist">
    <button
      v-for="opt in options"
      :key="String(opt.value)"
      type="button"
      role="tab"
      class="ui-seg__item"
      :class="{ 'is-active': model === opt.value }"
      :aria-selected="model === opt.value"
      @click="model = opt.value"
    >
      {{ opt.label }}
    </button>
  </div>
</template>

<style scoped>
.ui-seg {
  display: inline-flex;
  padding: 3px;
  border-radius: var(--radius-md);
  background: var(--color-surface-muted);
  border: 1px solid var(--color-border);
}
.ui-seg__item {
  border: none;
  background: transparent;
  padding: 4px 12px;
  border-radius: var(--radius-sm);
  cursor: pointer;
  color: var(--color-text-secondary);
  font-size: 13px;
}
.ui-seg__item.is-active {
  background: var(--color-surface);
  color: var(--color-primary);
  box-shadow: var(--shadow-card);
}
</style>
