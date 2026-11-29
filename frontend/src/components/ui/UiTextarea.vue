<script setup lang="ts">
/**
 * 自适应高度输入框。Enter 提交，Shift+Enter 换行；中文输入法组字过程中按 Enter 不提交。
 */
import { nextTick, ref, watch } from 'vue'

const props = withDefaults(
  defineProps<{ placeholder?: string; maxRows?: number; disabled?: boolean; maxlength?: number }>(),
  { maxRows: 6 },
)
const model = defineModel<string>({ default: '' })
const emit = defineEmits<{ submit: [] }>()

const el = ref<HTMLTextAreaElement>()
const composing = ref(false)

function resize() {
  const ta = el.value
  if (!ta) return
  ta.style.height = 'auto'
  const lineHeight = parseFloat(getComputedStyle(ta).lineHeight) || 22
  ta.style.height = `${Math.min(ta.scrollHeight, lineHeight * props.maxRows + 16)}px`
}

watch(model, () => nextTick(resize))

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Enter' && !e.shiftKey && !composing.value && !e.isComposing) {
    e.preventDefault()
    emit('submit')
  }
}

defineExpose({ focus: () => el.value?.focus() })
</script>

<template>
  <textarea
    ref="el"
    v-model="model"
    class="ui-textarea"
    rows="1"
    :placeholder="placeholder"
    :disabled="disabled"
    :maxlength="maxlength"
    @keydown="onKeydown"
    @compositionstart="composing = true"
    @compositionend="composing = false"
  />
</template>

<style scoped>
.ui-textarea {
  width: 100%;
  resize: none;
  border: none;
  outline: none;
  background: transparent;
  padding: 8px 0;
  line-height: 22px;
}
.ui-textarea::placeholder {
  color: var(--color-text-placeholder);
}
</style>
