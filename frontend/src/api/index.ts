import { http } from './http'
import type {
  ChatMessage,
  Conversation,
  DashboardOverview,
  InsightResult,
  KbDocument,
  PageResult,
  QueryLog,
  SourceChunk,
} from './types'

export const chatApi = {
  listConversations: (page = 1, size = 20) =>
    http.get<PageResult<Conversation>>('/conversations', { page, size }),
  listMessages: (id: number) => http.get<ChatMessage[]>(`/conversations/${id}/messages`),
  rename: (id: number, title: string) => http.patch<void>(`/conversations/${id}`, { title }),
  remove: (id: number) => http.delete<void>(`/conversations/${id}`),
}

export const insightApi = {
  query: (question: string) =>
    http.post<InsightResult>('/insight/query', { question }, { timeout: 90_000 }),
  history: () => http.get<QueryLog[]>('/insight/history'),
  suggestions: () => http.get<string[]>('/insight/suggestions'),
}

export const knowledgeApi = {
  list: () => http.get<KbDocument[]>('/knowledge/documents'),
  upload: (file: File, title?: string) => {
    const form = new FormData()
    form.append('file', file)
    if (title) form.append('title', title)
    return http.post<KbDocument>('/knowledge/documents', form)
  },
  remove: (id: number) => http.delete<void>(`/knowledge/documents/${id}`),
  search: (q: string) => http.get<SourceChunk[]>('/knowledge/search', { q }),
}

export const dashboardApi = {
  overview: (year: number) => http.get<DashboardOverview>('/dashboard/overview', { year }),
}
