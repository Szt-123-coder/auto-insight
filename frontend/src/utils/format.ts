export function formatNumber(v: unknown, digits = 0): string {
  const n = Number(v)
  if (!Number.isFinite(n)) return String(v ?? '-')
  return n.toLocaleString('zh-CN', { maximumFractionDigits: digits })
}

export function formatFileSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

export function formatTime(s?: string): string {
  if (!s) return ''
  return s.replace('T', ' ').slice(0, 16)
}
