export interface CrawlerTaskVO {
  id: number
  name: string
  type?: string
  targetUrl: string
  taskStatus: string
  cronExpr?: string
  latestResultId?: number
  latestResultStatus?: string
  latestProgressPct?: number
  latestResultStartedAt?: string
  createdAt?: string
  updatedAt?: string
}

export interface CrawlerTaskDetail {
  id: number
  name: string
  type?: string
  targetUrl: string
  authToken?: string
  crawlRules: Record<string, unknown>
  cronExpr?: string
  riskCheckEnabled: boolean
  forceBypassRobots: boolean
  taskStatus: string
  createdAt?: string
  updatedAt?: string
}

export interface CrawlerTaskForm {
  name: string
  type?: string
  targetUrl: string
  authToken?: string
  crawlRules: Record<string, unknown>
  cronExpr?: string
  riskCheckEnabled: boolean
  forceBypassRobots: boolean
}

export interface CrawlerJobResultVO {
  id: number
  taskId: number
  taskName?: string
  status: string
  progressPct: number
  failReason?: string
  resultPath?: string
  resultPreview?: Record<string, unknown>
  startedAt?: string
  finishedAt?: string
  durationMs?: number
  createdAt?: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface TaskQuery {
  page?: number
  size?: number
  type?: string
  name?: string
  targetUrl?: string
  taskStatus?: string
  latestResultStatus?: string
}

export interface ResultQuery {
  page?: number
  size?: number
  taskId?: number
  status?: string
}
