/** 请求头配置项 */
export interface RequestHeaderRow {
  name: string
  value: string
}

/** 单步爬取字段 */
export interface CrawlFieldRow {
  name: string
  selector: string
}

/** 多页流转：从列表页跟进入详情 */
export interface CrawlFollowConfig {
  enabled: boolean
  linkSelector: string
  linkAttr: string
  maxFollow: number
}

/** 爬取流程中的一步 */
export interface CrawlStepConfig {
  name: string
  url: string
  fields: CrawlFieldRow[]
  follow?: CrawlFollowConfig
}

export type CrawlMode = 'single' | 'pipeline'

export interface CrawlRulesModel {
  mode: CrawlMode
  requestHeaders: RequestHeaderRow[]
  fields: CrawlFieldRow[]
  steps: CrawlStepConfig[]
}

export function defaultCrawlRules(): CrawlRulesModel {
  return {
    mode: 'single',
    requestHeaders: [],
    fields: [{ name: 'title', selector: 'h1' }],
    steps: [
      {
        name: '列表页',
        url: '',
        fields: [{ name: 'title', selector: 'h1' }],
        follow: {
          enabled: false,
          linkSelector: 'a',
          linkAttr: 'href',
          maxFollow: 5
        }
      },
      {
        name: '详情页',
        url: '',
        fields: [{ name: 'content', selector: '.content' }]
      }
    ]
  }
}

/** 转为 API 所需的 crawlRules JSON */
export function toApiCrawlRules(model: CrawlRulesModel): Record<string, unknown> {
  const rules: Record<string, unknown> = {}
  const headers = model.requestHeaders.filter((h) => h.name.trim())
  if (headers.length) {
    rules.requestHeaders = headers.map((h) => ({ name: h.name.trim(), value: h.value }))
  }
  if (model.mode === 'single') {
    const selectors: Record<string, string> = {}
    for (const f of model.fields) {
      if (f.name.trim() && f.selector.trim()) {
        selectors[f.name.trim()] = f.selector.trim()
      }
    }
    rules.selectors = selectors
  } else {
    rules.steps = model.steps.map((step) => {
      const selectors: Record<string, string> = {}
      for (const f of step.fields) {
        if (f.name.trim() && f.selector.trim()) {
          selectors[f.name.trim()] = f.selector.trim()
        }
      }
      const item: Record<string, unknown> = {
        name: step.name,
        selectors
      }
      if (step.url.trim()) {
        item.url = step.url.trim()
      }
      if (step.follow?.enabled) {
        item.follow = {
          enabled: true,
          linkSelector: step.follow.linkSelector,
          linkAttr: step.follow.linkAttr || 'href',
          maxFollow: step.follow.maxFollow ?? 5
        }
      }
      return item
    })
  }
  return rules
}

/** 从 API crawlRules 解析为编辑模型 */
export function fromApiCrawlRules(raw: Record<string, unknown> | undefined): CrawlRulesModel {
  const base = defaultCrawlRules()
  if (!raw) return base

  if (Array.isArray(raw.requestHeaders)) {
    base.requestHeaders = (raw.requestHeaders as { name?: string; value?: string }[]).map((h) => ({
      name: h.name ?? '',
      value: h.value ?? ''
    }))
  }

  if (Array.isArray(raw.steps) && raw.steps.length > 0) {
    base.mode = 'pipeline'
    base.steps = (raw.steps as Record<string, unknown>[]).map((step, i) => {
      const selectors = (step.selectors ?? {}) as Record<string, string>
      const fields = Object.keys(selectors).length
        ? Object.entries(selectors).map(([name, selector]) => ({ name, selector }))
        : [{ name: '', selector: '' }]
      const followRaw = step.follow as Record<string, unknown> | undefined
      return {
        name: String(step.name ?? `步骤${i + 1}`),
        url: String(step.url ?? ''),
        fields,
        follow: {
          enabled: Boolean(followRaw?.enabled),
          linkSelector: String(followRaw?.linkSelector ?? 'a'),
          linkAttr: String(followRaw?.linkAttr ?? 'href'),
          maxFollow: Number(followRaw?.maxFollow ?? 5)
        }
      }
    })
    return base
  }

  const selectors = (raw.selectors ?? {}) as Record<string, string>
  const keys = Object.keys(selectors)
  base.fields = keys.length
    ? keys.map((k) => ({ name: k, selector: selectors[k] }))
    : [{ name: 'title', selector: 'h1' }]
  return base
}

export function hasValidCrawlFields(model: CrawlRulesModel): boolean {
  if (model.mode === 'single') {
    return model.fields.some((f) => f.name.trim() && f.selector.trim())
  }
  return model.steps.some((s) => s.fields.some((f) => f.name.trim() && f.selector.trim()))
}
