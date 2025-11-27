export type StatusKey = 'SUBMITTED' | 'PROCESSING' | 'APPROVED' | 'REJECTED'
export type TermKey = 'SHORT' | 'MEDIUM' | 'LONG'

export type StatsResponse = {
  loansByStatus?: Partial<Record<StatusKey, number>>
  loansByTerm?: Partial<Record<TermKey, number>>
  amountByStatus?: Partial<Record<StatusKey, number>>
}

export type TrafficFormState = {
  durationSeconds: number
  requestsPerSecond: number
  delayMillis: number
}

export type TrafficSummary = {
  scheduledRequests: number
  durationSeconds: number
  requestsPerSecond: number
  delayMillis: number
}

export type TrendSeries = {
  labels: string[]
  approved: number[]
  rejected: number[]
}
