/** 与后端 Result<T> 对应的统一响应结构 */
export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export type ChatMode = 'general' | 'kb'

export interface Conversation {
  id: number
  title: string
  mode: ChatMode
  updatedAt: string
}

export interface SourceChunk {
  docId: number
  title: string
  snippet: string
  score: number
}

export interface ChatMessage {
  id?: number
  role: 'user' | 'assistant'
  content: string
  sources?: SourceChunk[]
  createdAt?: string
  /** 前端状态：正在流式输出 */
  streaming?: boolean
  error?: boolean
}

export interface StreamEvent {
  type: 'meta' | 'delta' | 'done' | 'error'
  conversationId: number | null
  content: string | null
  sources: SourceChunk[] | null
}

export type ChartType = 'line' | 'bar' | 'pie' | 'table'

export interface ChartSpec {
  type: ChartType
  xField: string | null
  yFields: string[]
  title: string
}

export type Row = Record<string, string | number | null>

export interface InsightResult {
  question: string
  sql: string
  explanation: string
  columns: string[]
  rows: Row[]
  chart: ChartSpec
  fromCache: boolean
  costMs: number
}

export interface QueryLog {
  id: number
  question: string
  generatedSql: string | null
  chartType: string | null
  rowCount: number | null
  costMs: number
  success: number
  errorMsg: string | null
  fromCache: number
  createdAt: string
}

export type DocStatus = 'PROCESSING' | 'READY' | 'FAILED'

export interface KbDocument {
  id: number
  title: string
  fileName: string
  fileSize: number
  chunkCount: number | null
  status: DocStatus
  errorMsg: string | null
  createdAt: string
}

export interface DashboardOverview {
  kpi: {
    salesQty: number
    salesAmount: number
    nevRatio: number
    stockQty: number
    serviceOrders: number
  }
  monthlyTrend: Row[]
  regionShare: Row[]
  energyMix: Row[]
  inventoryByRegion: Row[]
  topFaultCodes: Row[]
}
