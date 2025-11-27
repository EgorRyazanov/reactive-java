import type { StatusKey, StatsResponse, TermKey, TrendSeries } from './types'

export const statusKeys: StatusKey[] = ['SUBMITTED', 'PROCESSING', 'APPROVED', 'REJECTED']
export const termKeys: TermKey[] = ['SHORT', 'MEDIUM', 'LONG']

export const statusColors: Record<StatusKey, string> = {
  SUBMITTED: '#0ea5e9',
  PROCESSING: '#fbbf24',
  APPROVED: '#22c55e',
  REJECTED: '#ef4444',
}

export const MAX_TREND_POINTS = 40

export const createInitialStats = (): StatsResponse => ({
  loansByStatus: {},
  loansByTerm: {},
  amountByStatus: {},
})

export const createInitialTrend = (): TrendSeries => ({
  labels: [],
  approved: [],
  rejected: [],
})
