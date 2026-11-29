/**
 * 基于 fetch + ReadableStream 的 SSE 客户端。
 *
 * 为什么不用原生 EventSource：它只支持 GET、不能自定义请求头，问题内容只能拼在 URL 上。
 * 这里手动解析 text/event-stream 格式：事件之间以空行分隔，每行形如 `event: xxx` / `data: xxx`。
 */
export interface SseOptions<T> {
  url: string
  body: unknown
  headers?: Record<string, string>
  signal?: AbortSignal
  onEvent: (data: T, event: string) => void
}

export async function postSse<T>({ url, body, headers, signal, onEvent }: SseOptions<T>) {
  const resp = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Accept: 'text/event-stream', ...headers },
    body: JSON.stringify(body),
    signal,
  })

  const contentType = resp.headers.get('content-type') ?? ''
  if (!resp.ok || !contentType.includes('text/event-stream')) {
    // 参数校验失败、限流等情况后端返回的是普通 JSON
    const json = await resp.json().catch(() => null)
    throw new Error(json?.message ?? `请求失败（${resp.status}）`)
  }

  const reader = resp.body!.pipeThrough(new TextDecoderStream()).getReader()
  let buffer = ''
  for (;;) {
    const { value, done } = await reader.read()
    if (done) break
    buffer += value
    // 网络分包可能把一个事件切成两半，只处理完整的事件，剩余部分留在 buffer
    let idx: number
    while ((idx = buffer.search(/\r?\n\r?\n/)) >= 0) {
      const raw = buffer.slice(0, idx)
      buffer = buffer.slice(idx).replace(/^\r?\n\r?\n/, '')
      dispatch(raw, onEvent)
    }
  }
  if (buffer.trim()) dispatch(buffer, onEvent)
}

function dispatch<T>(raw: string, onEvent: (data: T, event: string) => void) {
  let event = 'message'
  const dataLines: string[] = []
  for (const line of raw.split(/\r?\n/)) {
    if (line.startsWith('event:')) event = line.slice(6).trim()
    else if (line.startsWith('data:')) dataLines.push(line.slice(5).replace(/^ /, ''))
  }
  if (!dataLines.length) return
  try {
    onEvent(JSON.parse(dataLines.join('\n')) as T, event)
  } catch {
    // 忽略无法解析的心跳/注释行
  }
}
