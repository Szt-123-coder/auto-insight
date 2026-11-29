<script setup lang="ts">
import { nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { chatApi } from '@/api'
import type { ChatMode } from '@/api/types'
import { useChatStream } from '@/composables/useChatStream'
import { useConversationStore } from '@/stores/conversation'
import { UiButton, UiEmpty, UiSegmented, UiTag, UiTextarea, toast } from '@/components/ui'
import ChatBubble from '@/components/biz/ChatBubble.vue'

defineOptions({ name: 'ChatView' }) // KeepAlive 依赖组件名，切换页面后保留对话状态

const route = useRoute()
const router = useRouter()
const store = useConversationStore()
const { list } = storeToRefs(store)

const mode = ref<ChatMode>('general')
const input = ref('')
const scroller = ref<HTMLElement>()
const showList = ref(false) // H5 下会话列表以抽屉形式展示

const { messages, conversationId, sending, send, stop, reset } = useChatStream((id) => {
  router.replace(`/chat/${id}`)
  store.refresh()
})

const examples: Record<ChatMode, string[]> = {
  general: ['帮我写一段经销商月度销售复盘的提纲', 'Spring AI 的 ChatClient 怎么做多轮对话？'],
  kb: [
    'P0A80 故障码怎么排查？',
    '星驰 S5 的机油规格和保养周期是多少？',
    '绝缘电阻低应该检查哪些部件？',
  ],
}

async function openConversation(id: number | null) {
  showList.value = false
  if (id === null) {
    reset()
    return
  }
  if (id === conversationId.value) return
  const history = await chatApi.listMessages(id)
  const conv = list.value.find((c) => c.id === id)
  if (conv) mode.value = conv.mode
  reset(id, history)
  scrollToBottom()
}

function newChat() {
  router.push('/chat')
}

async function submit(text = input.value) {
  if (!text.trim() || sending.value) return
  input.value = ''
  await send(text, mode.value)
}

async function removeConversation(id: number) {
  await store.remove(id)
  toast.success('已删除')
  if (id === conversationId.value) newChat()
}

async function renameConversation(id: number, old: string) {
  const title = window.prompt('重命名会话', old)?.trim()
  if (title && title !== old) await store.rename(id, title)
}

// 自动滚动到底部；用户手动上翻查看历史时不打断
function scrollToBottom(force = true) {
  nextTick(() => {
    const el = scroller.value
    if (!el) return
    const nearBottom = el.scrollHeight - el.scrollTop - el.clientHeight < 120
    if (force || nearBottom) el.scrollTop = el.scrollHeight
  })
}
watch(
  () => messages.value[messages.value.length - 1]?.content,
  () => scrollToBottom(false),
)

watch(
  () => route.params.id,
  (id) => openConversation(id ? Number(id) : null),
)

onMounted(() => {
  store.refresh()
  const id = route.params.id
  if (id) openConversation(Number(id))
})
</script>

<template>
  <div class="chat">
    <aside class="conv" :class="{ 'is-open': showList }">
      <UiButton type="primary" block @click="newChat">+ 新建对话</UiButton>
      <ul class="conv__list">
        <li
          v-for="c in list"
          :key="c.id"
          :class="{ 'is-active': c.id === conversationId }"
          @click="router.push(`/chat/${c.id}`)"
        >
          <UiTag v-if="c.mode === 'kb'" type="primary">知识库</UiTag>
          <span class="conv__title">{{ c.title }}</span>
          <span class="conv__ops" @click.stop>
            <button title="重命名" @click="renameConversation(c.id, c.title)">✎</button>
            <button title="删除" @click="removeConversation(c.id)">✕</button>
          </span>
        </li>
      </ul>
      <UiEmpty v-if="!list.length" text="还没有对话" />
    </aside>
    <div v-if="showList" class="mask" @click="showList = false" />

    <section class="panel">
      <header class="panel__header">
        <button class="list-toggle" aria-label="会话列表" @click="showList = true">☰</button>
        <UiSegmented
          v-model="mode"
          :options="[
            { label: '通用问答', value: 'general' },
            { label: '售后知识库', value: 'kb' },
          ]"
          :class="{ 'is-locked': conversationId !== null }"
        />
        <span v-if="conversationId !== null" class="hint">模式在新建对话时生效</span>
      </header>

      <div ref="scroller" class="panel__messages">
        <div v-if="!messages.length" class="welcome">
          <h2>{{ mode === 'kb' ? '售后技术支持助手' : 'AutoInsight 智能助手' }}</h2>
          <p>
            {{
              mode === 'kb'
                ? '基于上传的维修手册回答，答案会标注引用来源'
                : '通用问答，支持多轮对话和 Markdown 渲染'
            }}
          </p>
          <div class="examples">
            <UiTag v-for="e in examples[mode]" :key="e" clickable @click="submit(e)">{{ e }}</UiTag>
          </div>
        </div>
        <ChatBubble v-for="(m, i) in messages" :key="i" :message="m" />
      </div>

      <footer class="panel__input">
        <UiTextarea
          v-model="input"
          :placeholder="
            mode === 'kb' ? '描述故障现象或输入故障码…' : '输入问题，Enter 发送，Shift+Enter 换行'
          "
          :maxlength="4000"
          @submit="submit()"
        />
        <UiButton v-if="sending" @click="stop">停止</UiButton>
        <UiButton v-else type="primary" :disabled="!input.trim()" @click="submit()">发送</UiButton>
      </footer>
    </section>
  </div>
</template>

<style scoped>
.chat {
  display: flex;
  height: 100%;
}
.conv {
  flex: none;
  width: 250px;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4) var(--space-3);
  border-right: 1px solid var(--color-border);
  background: var(--color-surface);
  overflow-y: auto;
}
.conv__list {
  list-style: none;
  margin: 0;
  padding: 0;
}
.conv__list li {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 10px;
  border-radius: var(--radius-md);
  cursor: pointer;
}
.conv__list li:hover,
.conv__list li.is-active {
  background: var(--color-surface-muted);
}
.conv__list li.is-active {
  color: var(--color-primary);
}
.conv__title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.conv__ops {
  display: none;
}
.conv__list li:hover .conv__ops {
  display: flex;
}
.conv__ops button {
  border: none;
  background: none;
  cursor: pointer;
  color: var(--color-text-secondary);
  padding: 0 3px;
}
.panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.panel__header {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-5);
  border-bottom: 1px solid var(--color-border);
  background: var(--color-surface);
}
.is-locked {
  pointer-events: none;
  opacity: 0.6;
}
.hint {
  font-size: 12px;
  color: var(--color-text-placeholder);
}
.list-toggle {
  display: none;
  border: none;
  background: none;
  font-size: 18px;
  cursor: pointer;
}
.panel__messages {
  flex: 1;
  overflow-y: auto;
  padding: var(--space-5);
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.welcome {
  margin: auto;
  text-align: center;
  max-width: 520px;
}
.welcome p {
  color: var(--color-text-secondary);
}
.examples {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: var(--space-2);
}
.panel__input {
  display: flex;
  align-items: flex-end;
  gap: var(--space-3);
  margin: 0 var(--space-5) var(--space-5);
  padding: 4px 8px 8px 14px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
}
.panel__input:focus-within {
  border-color: var(--color-primary);
}
.mask {
  display: none;
}

@media (max-width: 768px) {
  .conv {
    position: fixed;
    inset: 0 auto 0 0;
    z-index: 20;
    width: 78vw;
    transform: translateX(-100%);
    transition: transform 0.2s;
  }
  .conv.is-open {
    transform: none;
  }
  .conv__ops {
    display: flex;
  }
  .mask {
    display: block;
    position: fixed;
    inset: 0;
    z-index: 10;
    background: rgba(0, 0, 0, 0.35);
  }
  .list-toggle {
    display: block;
  }
  .hint {
    display: none;
  }
  .panel__header,
  .panel__messages {
    padding-left: var(--space-4);
    padding-right: var(--space-4);
  }
  .panel__input {
    margin: 0 var(--space-3) var(--space-3);
  }
}
</style>
