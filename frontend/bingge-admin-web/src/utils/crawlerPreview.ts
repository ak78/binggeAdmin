/** 从 crawlRules 构建 fetch 可用的请求头 */
export function buildFetchHeaders(
  crawlRules?: Record<string, unknown>
): Record<string, string> {
  const headers: Record<string, string> = {}
  const list = crawlRules?.requestHeaders
  if (!Array.isArray(list)) return headers
  for (const item of list) {
    const row = item as { name?: string; value?: string }
    const name = row.name?.trim()
    if (name) headers[name] = row.value ?? ''
  }
  return headers
}

export function hasCustomRequestHeaders(crawlRules?: Record<string, unknown>): boolean {
  return Object.keys(buildFetchHeaders(crawlRules)).length > 0
}

export function resolvePreviewUrl(targetUrl: string, stepUrl?: string): string {
  const url = (stepUrl?.trim() || targetUrl?.trim() || '').trim()
  try {
    return new URL(url).href
  } catch {
    return url
  }
}

export function openPreviewInNewTab(url: string) {
  if (!url) return
  window.open(url, '_blank', 'noopener,noreferrer')
}

/** 同源代理嵌入预览 iframe 地址（走 Vite / 网关 /api 前缀） */
export function buildEmbedIframeSrc(embedId: string): string {
  const base = (import.meta.env.VITE_APP_BASE_API as string) || '/api'
  const path = `/modules/crawler/tasks/embed-session/${embedId}`
  if (base.startsWith('http://') || base.startsWith('https://')) {
    return `${base.replace(/\/$/, '')}${path}`
  }
  const prefix = base.startsWith('/') ? base : `/${base}`
  return `${prefix.replace(/\/$/, '')}${path}`
}

export type PageEmbedMode = 'proxy' | 'direct'

/** 是否像内网/本机地址（直链 iframe 易被拒或连接失败） */
export function suggestProxyEmbed(url: string): boolean {
  try {
    const host = new URL(url).hostname.toLowerCase()
    return (
      host === 'localhost' ||
      host === '127.0.0.1' ||
      host === '0.0.0.0' ||
      host.endsWith('.local') ||
      /^10\./.test(host) ||
      /^192\.168\./.test(host) ||
      /^172\.(1[6-9]|2\d|3[01])\./.test(host)
    )
  } catch {
    return false
  }
}
