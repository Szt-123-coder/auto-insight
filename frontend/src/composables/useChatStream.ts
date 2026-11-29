import { ref } from 'vue'
import type { ChatMessage, ChatMode, StreamEvent } from '@/api/types'
import { postSse } from '@/utils/sse'

/**
 * 流式对话逻辑（与 UI 解耦，可复用到 H5 / 小程序 webview 等不同页面）。
 */
export function useChatStream(onConversationCreated?: (id: number) => void) {
  const messages = ref<ChatMessage[]>([])
  const conversationId = ref<number | null>(null)
  const sending = ref(false)
  let controller: AbortController | null = null

  async function send(content: string, mode: ChatMode) {
    if (sending.value || !content.trim()) return
    sending.value = true
    messages.value.push({ role: 'user', content })
    messages.value.push({ role: 'assistant', content: '', streaming: true })
    // 注意：必须通过数组下标拿到响应式代理再修改，直接改上面 push 进去的原始对象不会触发更新
    const reply = messages.value[messages.value.length - 1]

    controller = new AbortController()
    try {
      await postSse<StreamEvent>({
        url: '/api/chat/stream',
        body: { conversationId: conversationId.value, content, mode },
        headers: { 'X-User-Id': localStorage.getItem('userId') ?? '1' },
        signal: controller.signal,
        onEvent: (e) => {
          switch (e.type) {
            case 'meta':
              if (conversationId.value === null && e.conversationId) {
                conversationId.value = e.conversationId
                onConversationCreated?.(e.conversationId)
              }
              reply.sources = e.sources ?? []
              break
            case 'delta':
              reply.content += e.content ?? ''
              break
            case 'error':
              reply.error = true
              reply.content ||= e.content ?? 'AI 服务异常'
              break
          }
        },
      })
    } catch (err) {
      if ((err as Error).name !== 'AbortError') {
        reply.error = true
        reply.content ||= (err as Error).message
      }
    } finally {
      reply.streaming = false
      sending.value = false
      controller = null
    }
  }

  /** 停止生成：中断 fetch，后端感知到连接断开后会取消对模型的订阅 */
  function stop() {
    controller?.abort()
  }

  function reset(id: number | null = null, history: ChatMessage[] = []) {
    stop()
    conversationId.value = id
    messages.value = history
  }

  return { messages, conversationId, sending, send, stop, reset }
}
