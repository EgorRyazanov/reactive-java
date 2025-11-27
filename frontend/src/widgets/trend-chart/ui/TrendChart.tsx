import { Box, Paper, Typography } from '@mui/material'
import { Line } from 'react-chartjs-2'
import type { ChartOptions } from 'chart.js'
import type { TrendSeries } from '../../../entities/statistics'

type TrendChartProps = {
  trend: TrendSeries
}

const lineOptions: ChartOptions<'line'> = {
  responsive: true,
  animation: false,
  plugins: { legend: { position: 'bottom' } },
  scales: { y: { beginAtZero: true, ticks: { precision: 0 } } },
}

export function TrendChart({ trend }: TrendChartProps) {
  const lineData = {
    labels: [...trend.labels],
    datasets: [
      {
        label: 'Approved',
        data: trend.approved,
        borderColor: '#22c55e',
        tension: 0.4,
        fill: false,
      },
      {
        label: 'Rejected',
        data: trend.rejected,
        borderColor: '#ef4444',
        tension: 0.4,
        fill: false,
      },
    ],
  }

  return (
    <Paper sx={{ p: 3, borderRadius: 2, boxShadow: '0 12px 24px rgba(15, 23, 42, 0.08)' }}>
      <Typography variant="h6" gutterBottom>
        Динамика одобрений/отказов
      </Typography>
      <Box sx={{ width: '100%' }}>
        <Line data={lineData} options={lineOptions} />
      </Box>
    </Paper>
  )
}
