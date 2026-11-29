<script setup lang="ts">
/** 知识库回答的引用来源，可展开查看原文片段 */
import type { SourceChunk } from '@/api/types'

defineProps<{ sources: SourceChunk[] }>()
</script>

<template>
  <div class="sources">
    <div class="sources__title">引用来源</div>
    <details v-for="(s, i) in sources" :key="i" class="sources__item">
      <summary>
        <span class="idx">[{{ i + 1 }}]</span>
        {{ s.title }}
        <span class="score">相关度 {{ (s.score * 100).toFixed(0) }}%</span>
      </summary>
      <p>{{ s.snippet }}</p>
    </details>
  </div>
</template>

<style scoped>
.sources {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--color-border);
  font-size: 13px;
}
.sources__title {
  color: var(--color-text-secondary);
  margin-bottom: 4px;
}
.sources__item summary {
  cursor: pointer;
  padding: 2px 0;
}
.idx {
  color: var(--color-primary);
  font-weight: 600;
}
.score {
  margin-left: 6px;
  color: var(--color-text-placeholder);
  font-size: 12px;
}
.sources__item p {
  margin: 4px 0 8px 22px;
  white-space: pre-wrap;
  color: var(--color-text-secondary);
}
</style>
