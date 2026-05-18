/** Cron 调度表单状态（6 位 Quartz：秒 分 时 日 月 周） */
export type ScheduleType = 'manual' | 'scheduled'
export type CronPreset = 'hourly' | 'daily' | 'weekly' | 'custom'

export interface CronFormState {
  scheduleType: ScheduleType
  preset: CronPreset
  minute: number
  hour: number
  weekDay: number
  customCron: string
}

export const WEEKDAY_OPTIONS = [
  { label: '周一', value: 2 },
  { label: '周二', value: 3 },
  { label: '周三', value: 4 },
  { label: '周四', value: 5 },
  { label: '周五', value: 6 },
  { label: '周六', value: 7 },
  { label: '周日', value: 1 }
]

export function defaultCronForm(): CronFormState {
  return {
    scheduleType: 'manual',
    preset: 'daily',
    minute: 0,
    hour: 8,
    weekDay: 2,
    customCron: '0 0 8 * * ?'
  }
}

export function buildCronExpr(state: CronFormState): string {
  if (state.scheduleType === 'manual') {
    return ''
  }
  if (state.preset === 'custom') {
    return state.customCron.trim()
  }
  if (state.preset === 'hourly') {
    return `0 ${state.minute} * * * ?`
  }
  if (state.preset === 'daily') {
    return `0 ${state.minute} ${state.hour} * * ?`
  }
  if (state.preset === 'weekly') {
    return `0 ${state.minute} ${state.hour} ? * ${state.weekDay}`
  }
  return ''
}

export function describeCron(expr: string): string {
  if (!expr?.trim()) return '仅手动执行'
  const state = parseCronExpr(expr)
  if (state.scheduleType === 'manual') return '仅手动执行'
  if (state.preset === 'hourly') return `每小时第 ${state.minute} 分`
  if (state.preset === 'daily') return `每天 ${pad(state.hour)}:${pad(state.minute)}`
  if (state.preset === 'weekly') {
    const w = WEEKDAY_OPTIONS.find((o) => o.value === state.weekDay)?.label ?? ''
    return `每周${w} ${pad(state.hour)}:${pad(state.minute)}`
  }
  return `自定义：${expr}`
}

export function parseCronExpr(expr: string): CronFormState {
  const base = defaultCronForm()
  if (!expr?.trim()) {
    base.scheduleType = 'manual'
    return base
  }
  base.scheduleType = 'scheduled'
  const e = expr.trim()

  const hourly = /^0 (\d{1,2}) \* \* \* \?$/.exec(e)
  if (hourly) {
    base.preset = 'hourly'
    base.minute = Number(hourly[1])
    return base
  }

  const daily = /^0 (\d{1,2}) (\d{1,2}) \* \* \?$/.exec(e)
  if (daily) {
    base.preset = 'daily'
    base.minute = Number(daily[1])
    base.hour = Number(daily[2])
    return base
  }

  const weekly = /^0 (\d{1,2}) (\d{1,2}) \? \* (\d)$/.exec(e)
  if (weekly) {
    base.preset = 'weekly'
    base.minute = Number(weekly[1])
    base.hour = Number(weekly[2])
    base.weekDay = Number(weekly[3])
    return base
  }

  base.preset = 'custom'
  base.customCron = e
  return base
}

function pad(n: number) {
  return String(n).padStart(2, '0')
}
