<script setup lang="ts">
import { computed } from 'vue'
import { renderMarkdown } from '@/utils/markdown'

const props = defineProps<{ source: string }>()
const html = computed(() => renderMarkdown(props.source))
</script>

<template>
  <!-- eslint-disable-next-line vue/no-v-html -- 已经过 DOMPurify 消毒 -->
  <div class="markdown" v-html="html" />
</template>

<style scoped>
.markdown {
  word-break: break-word;
}
.markdown :deep(p) {
  margin: 0 0 8px;
}
.markdown :deep(p:last-child) {
  margin-bottom: 0;
}
.markdown :deep(pre) {
  background: var(--color-surface-muted);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  padding: 10px 12px;
  overflow-x: auto;
  font-size: 13px;
}
.markdown :deep(code) {
  font-size: 0.92em;
}
.markdown :deep(:not(pre) > code) {
  background: var(--color-surface-muted);
  padding: 1px 5px;
  border-radius: 4px;
}
.markdown :deep(table) {
  border-collapse: collapse;
  margin: 8px 0;
  display: block;
  overflow-x: auto;
}
.markdown :deep(th),
.markdown :deep(td) {
  border: 1px solid var(--color-border);
  padding: 4px 10px;
}
.markdown :deep(ol),
.markdown :deep(ul) {
  padding-left: 20px;
  margin: 4px 0 8px;
}
</style>
