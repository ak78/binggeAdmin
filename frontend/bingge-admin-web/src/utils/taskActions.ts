import type { CrawlerTaskVO } from '@/types/modules/crawler'

/** 任务是否处于执行中（含排队） */
export function isTaskRunning(row: CrawlerTaskVO): boolean {
  return (
    row.taskStatus === 'RUNNING' ||
    row.latestResultStatus === 'RUNNING' ||
    row.latestResultStatus === 'QUEUED'
  )
}

/** 是否可停止（仅进行中） */
export function canStopTask(row: CrawlerTaskVO): boolean {
  return isTaskRunning(row)
}

/** 是否可手动执行 */
export function canStartTask(row: CrawlerTaskVO): boolean {
  return !isTaskRunning(row)
}
