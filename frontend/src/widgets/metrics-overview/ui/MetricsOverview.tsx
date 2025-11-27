import Grid from '@mui/material/GridLegacy'
import { Box, LinearProgress, Paper, Stack, Typography } from '@mui/material'
import { statusColors, statusKeys } from '../../../entities/statistics'
import type { StatsResponse } from '../../../entities/statistics'

type MetricsOverviewProps = {
  stats: StatsResponse
  totalRequests: number
  totalAmount: number
  generationDetails: string
}

const StatCard = ({ label, value, subtitle }: { label: string; value: string; subtitle: string }) => (
  <Paper
    elevation={0}
    sx={{
      p: 2,
      border: '1px solid #e2e8f0',
      borderRadius: 2,
      boxShadow: '0 10px 20px rgba(15, 23, 42, 0.05)',
      backgroundColor: '#ffffff',
    }}
  >
    <Typography variant="overline" sx={{ color: '#475569', letterSpacing: '0.08em' }}>
      {label}
    </Typography>
    <Typography variant="h5" sx={{ fontWeight: 700, mt: 0.5 }}>
      {value}
    </Typography>
    <Typography variant="body2" sx={{ color: '#64748b', mt: 0.5 }}>
      {subtitle}
    </Typography>
  </Paper>
)

const StatusRow = ({ status, value, total }: { status: string; value: number; total: number }) => {
  const percentage = total > 0 ? (value / total) * 100 : 0
  return (
    <Box
      sx={{
        display: 'grid',
        gridTemplateColumns: '120px 1fr 60px',
        gap: 1,
        alignItems: 'center',
      }}
    >
      <Typography variant="body2" sx={{ color: '#475569' }}>
        {status}
      </Typography>
      <LinearProgress
        variant="determinate"
        value={percentage}
        sx={{
          height: 12,
          borderRadius: 999,
          backgroundColor: '#e2e8f0',
          '& .MuiLinearProgress-bar': {
            background: `linear-gradient(120deg, ${statusColors[status as keyof typeof statusColors]}, ${statusColors[status as keyof typeof statusColors]}cc)`,
          },
        }}
      />
      <Typography variant="subtitle2" sx={{ textAlign: 'right', fontWeight: 700 }}>
        {value}
      </Typography>
    </Box>
  )
}

export function MetricsOverview({ stats, totalRequests, totalAmount, generationDetails }: MetricsOverviewProps) {
  return (
    <Paper
      sx={{
        p: 3,
        borderRadius: 2,
        background: 'linear-gradient(120deg, #f8fafc 0%, #ffffff 100%)',
        boxShadow: '0 12px 24px rgba(15, 23, 42, 0.08)',
      }}
    >
      <Typography variant="h6" gutterBottom>
        Дашборд
      </Typography>

      <Grid container spacing={2} sx={{ mb: 1 }}>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Заявок всего" value={`${totalRequests}`} subtitle="Включая все статусы" />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard
            label="Одобрено"
            value={`${stats.loansByStatus?.APPROVED ?? 0}`}
            subtitle="Всего одобренных заявок"
          />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard
            label="Отклонено"
            value={`${stats.loansByStatus?.REJECTED ?? 0}`}
            subtitle="Все отказы"
          />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard
            label="Сумма выдач"
            value={`${totalAmount.toLocaleString('ru-RU')} ₽`}
            subtitle={generationDetails}
          />
        </Grid>
      </Grid>

      <Stack spacing={1.2} sx={{ mt: 1 }}>
        {statusKeys.map((status) => (
          <StatusRow key={status} status={status} value={stats.loansByStatus?.[status] ?? 0} total={totalRequests} />
        ))}
      </Stack>
    </Paper>
  )
}
