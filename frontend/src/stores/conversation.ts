import { defineStore } from 'pinia'
import { ref } from 'vue'
import { chatApi } from '@/api'
import type { Conversation } from '@/api/types'

export const useConversationStore = defineStore('conversation', () => {
  const list = ref<Conversation[]>([])
  const loading = ref(false)

  async function refresh() {
    loading.value = true
    try {
      list.value = (await chatApi.listConversations()).records
    } finally {
      loading.value = false
    }
  }

  async function rename(id: number, title: string) {
    await chatApi.rename(id, title)
    const item = list.value.find((c) => c.id === id)
    if (item) item.title = title
  }

  /** 乐观更新：先从列表移除，失败再恢复 */
  async function remove(id: number) {
    const backup = [...list.value]
    list.value = list.value.filter((c) => c.id !== id)
    try {
      await chatApi.remove(id)
    } catch (e) {
      list.value = backup
      throw e
    }
  }

  return { list, loading, refresh, rename, remove }
})
