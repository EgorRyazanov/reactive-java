import Grid from '@mui/material/GridLegacy'
import { Paper, Typography } from '@mui/material'
import { Bar, Doughnut } from 'react-chartjs-2'
import type { ChartOptions } from 'chart.js'
import { statusKeys, termKeys } from '../../../entities/statistics'
import type { StatsResponse } from '../../../entities/statistics'

type PortfolioBreakdownProps = {
  stats: StatsResponse
}

const pieOptions: ChartOptions<'doughnut'> = {
  responsive: true,
  animation: false,
  plugins: { legend: { position: 'bottom' } },
}

const termOptions: ChartOptions<'bar'> = {
  responsive: true,
  animation: false,
  scales: {
    y: { beginAtZero: true, ticks: { precision: 0 } },
  },
  plugins: { legend: { display: false } },
}

export function PortfolioBreakdown({ stats }: PortfolioBreakdownProps) {
  const pieData = {
    labels: statusKeys,
    datasets: [
      {
        data: statusKeys.map((key) => stats.loansByStatus?.[key] ?? 0),
        backgroundColor: ['#0ea5e9', '#fbbf24', '#22c55e', '#ef4444'],
      },
    ],
  }

  const termData = {
    labels: termKeys,
    datasets: [
      {
        label: 'Количество',
        data: termKeys.map((key) => stats.loansByTerm?.[key] ?? 0),
        backgroundColor: '#3b82f6',
      },
    ],
  }

  return (
    <Paper sx={{ p: 3, borderRadius: 2, boxShadow: '0 12px 24px rgba(15, 23, 42, 0.08)' }}>
      <Typography variant="h6" gutterBottom>
        Разрезы портфеля
      </Typography>
      <Grid container spacing={2} alignItems="stretch" sx={{ mt: 1 }}>
        <Grid item xs={12} md={6}>
          <Paper elevation={0} sx={{ p: 2, height: '100%', borderRadius: 2, border: '1px solid #e2e8f0' }}>
            <Typography variant="subtitle1" sx={{ mb: 1 }}>
              Распределение статусов
            </Typography>
            <Doughnut data={pieData} options={pieOptions} />
          </Paper>
        </Grid>
        <Grid item xs={12} md={6}>
          <Paper elevation={0} sx={{ p: 2, height: '100%', borderRadius: 2, border: '1px solid #e2e8f0' }}>
            <Typography variant="subtitle1" sx={{ mb: 1 }}>
              Распределение по срокам
            </Typography>
            <Bar data={termData} options={termOptions} />
          </Paper>
        </Grid>
      </Grid>
    </Paper>
  )
}
