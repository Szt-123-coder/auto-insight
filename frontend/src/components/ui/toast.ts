import { reactive } from 'vue'

export interface ToastItem {
  id: number
  type: 'success' | 'error' | 'info'
  text: string
}

/**
 * 全局轻提示。状态放在模块级 reactive 中，任何地方（包括 axios 拦截器这类非组件代码）都能调用，
 * 由挂在 App 根部的 <UiToastHost> 负责渲染。
 */
export const toastState = reactive<{ items: ToastItem[] }>({ items: [] })
let seq = 0

function push(type: ToastItem['type'], text: string, duration = 3000) {
  // 相同内容的提示去重，避免并发请求失败时刷屏
  if (toastState.items.some((t) => t.text === text)) return
  const id = ++seq
  toastState.items.push({ id, type, text })
  setTimeout(() => {
    const i = toastState.items.findIndex((t) => t.id === id)
    if (i >= 0) toastState.items.splice(i, 1)
  }, duration)
}

export const toast = {
  success: (text: string) => push('success', text),
  error: (text: string) => push('error', text, 4000),
  info: (text: string) => push('info', text),
}
