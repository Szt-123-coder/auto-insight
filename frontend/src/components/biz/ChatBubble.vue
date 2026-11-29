<script setup lang="ts">
import type { ChatMessage } from '@/api/types'
import MarkdownView from './MarkdownView.vue'
import SourceList from './SourceList.vue'

defineProps<{ message: ChatMessage }>()
</script>

<template>
  <div class="bubble-row" :class="`is-${message.role}`">
    <div class="avatar" aria-hidden="true">{{ message.role === 'user' ? '我' : 'AI' }}</div>
    <div class="bubble" :class="{ 'is-error': message.error }">
      <template v-if="message.role === 'user'">{{ message.content }}</template>
      <template v-else>
        <MarkdownView v-if="message.content" :source="message.content" />
        <span v-if="message.streaming" class="cursor" />
        <SourceList v-if="message.sources?.length" :sources="message.sources" />
      </template>
    </div>
  </div>
</template>

<style scoped>
.bubble-row {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}
.bubble-row.is-user {
  flex-direction: row-reverse;
}
.avatar {
  flex: none;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 12px;
  font-weight: 600;
  background: var(--color-primary-soft);
  color: var(--color-primary);
}
.is-user .avatar {
  background: var(--color-primary);
  color: #fff;
}
.bubble {
  max-width: min(760px, 85%);
  padding: 10px 14px;
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  min-width: 0;
}
.is-user .bubble {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: #fff;
  white-space: pre-wrap;
}
.bubble.is-error {
  border-color: var(--color-danger);
  color: var(--color-danger);
}
.cursor {
  display: inline-block;
  width: 8px;
  height: 16px;
  margin-left: 2px;
  vertical-align: text-bottom;
  background: var(--color-primary);
  animation: blink 1s steps(1) infinite;
}
@keyframes blink {
  50% {
    opacity: 0;
  }
}
</style>
