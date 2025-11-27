import { useEffect, useMemo, useState } from 'react'
import Grid from '@mui/material/GridLegacy'
import { Container, Stack, Typography } from '@mui/material'
import {
  MAX_TREND_POINTS,
  createInitialStats,
  createInitialTrend,
  fetchStatistics,
  openStatisticsStream,
  statusKeys,
} from '../../../entities/statistics'
import type { StatsResponse, TrendSeries } from '../../../entities/statistics'
import { ControlPanel } from '../../../widgets/control-panel'
import { MetricsOverview } from '../../../widgets/metrics-overview'
import { PortfolioBreakdown } from '../../../widgets/portfolio-breakdown'
import { TrendChart } from '../../../widgets/trend-chart'
import '../../../shared/config/chart'

export function DashboardPage() {
  const [stats, setStats] = useState<StatsResponse>(createInitialStats)
  const [trend, setTrend] = useState<TrendSeries>(createInitialTrend)

  useEffect(() => {
    let cancelled = false
    let eventSource: EventSource | null = null

    const loadStats = async () => {
      try {
        const payload = await fetchStatistics()
        if (!cancelled) setStats(payload)
      } catch (error) {
        console.error('Не удалось загрузить статистику', error)
      }
    }

    const connectSse = () => {
      const source = openStatisticsStream()
      eventSource = source
      source.addEventListener('statistics', (event: MessageEvent<string>) => {
        if (cancelled) return
        const payload: StatsResponse = JSON.parse(event.data)
        setStats(payload)
      })
      source.onerror = () => {
        source.close()
        if (!cancelled) {
          setTimeout(connectSse, 2000)
        }
      }
    }

    loadStats()
    connectSse()

    return () => {
      cancelled = true
      eventSource?.close()
    }
  }, [])

  useEffect(() => {
    const approved = stats.loansByStatus?.APPROVED ?? 0
    const rejected = stats.loansByStatus?.REJECTED ?? 0
    const label = new Date().toLocaleTimeString()
    setTrend((prev) => {
      const labels = [...prev.labels, label].slice(-MAX_TREND_POINTS)
      const approvedSeries = [...prev.approved, approved].slice(-MAX_TREND_POINTS)
      const rejectedSeries = [...prev.rejected, rejected].slice(-MAX_TREND_POINTS)
      return { labels, approved: approvedSeries, rejected: rejectedSeries }
    })
  }, [stats.loansByStatus?.APPROVED, stats.loansByStatus?.REJECTED])

  const totalRequests = useMemo(
    () => statusKeys.reduce((acc, key) => acc + (stats.loansByStatus?.[key] ?? 0), 0),
    [stats.loansByStatus],
  )

  const totalAmount = useMemo(
    () => statusKeys.reduce((acc, key) => acc + Number(stats.amountByStatus?.[key] ?? 0), 0),
    [stats.amountByStatus],
  )

  const generationDetails = `Заявок: ${totalRequests} • Short/Med/Long: ${stats.loansByTerm?.SHORT ?? 0} / ${stats.loansByTerm?.MEDIUM ?? 0} / ${stats.loansByTerm?.LONG ?? 0}`

  const handleReset = () => {
    setStats(createInitialStats())
    setTrend(createInitialTrend())
  }

  return (
    <Container maxWidth="xl" sx={{ py: 3 }}>
      <Stack spacing={3}>
        <Typography variant="h4" align="center" fontWeight={700}>
          Reactive Loans Demo
        </Typography>

        <Grid container spacing={3} alignItems="stretch">
          <Grid item xs={12} md={4} lg={3}>
            <ControlPanel onReset={handleReset} />
          </Grid>

          <Grid item xs={12} md={8} lg={9}>
            <Stack spacing={2}>
              <MetricsOverview
                stats={stats}
                totalAmount={totalAmount}
                totalRequests={totalRequests}
                generationDetails={generationDetails}
              />
              <TrendChart trend={trend} />
              <PortfolioBreakdown stats={stats} />
            </Stack>
          </Grid>
        </Grid>
      </Stack>
    </Container>
  )
}
